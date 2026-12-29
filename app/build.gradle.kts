import java.util.Properties
import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

val localPropertiesFile = rootProject.file("local.properties")
val localProps = Properties().apply {
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

fun resolveConfigProperty(name: String, defaultValue: String): String {
    val cliOverride = gradle.startParameter.projectProperties[name]?.trim()?.takeIf { it.isNotEmpty() }
    val gradleProp = providers.gradleProperty(name).orNull?.trim()?.takeIf { it.isNotEmpty() }
    val environmentOverride = providers.environmentVariable(name).orNull?.trim()?.takeIf { it.isNotEmpty() }
    val localOverride = localProps.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }
    return cliOverride ?: gradleProp ?: environmentOverride ?: localOverride ?: defaultValue
}

fun resolveHttpsApiUrl(name: String): String {
    val value = resolveConfigProperty(name, "")
    require(value.isNotBlank()) {
        "$name must be provided through Gradle, an environment variable, or local.properties."
    }
    val uri = URI(value)
    require(
        uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.rawUserInfo == null &&
            uri.rawQuery == null &&
            uri.rawFragment == null
    ) {
        "$name must be an HTTPS base URL without credentials, query parameters, or fragments."
    }
    return if (value.endsWith("/")) value else "$value/"
}

fun resolveCurrentBranch(): String {
    val ciBranch = listOf(
        "GITHUB_HEAD_REF",
        "GITHUB_REF_NAME",
        "CI_COMMIT_REF_NAME",
        "BUILD_SOURCEBRANCHNAME",
        "GIT_BRANCH"
    ).firstNotNullOfOrNull { name ->
        providers.environmentVariable(name).orNull?.trim()?.takeIf { it.isNotEmpty() }
    }
    val branch = ciBranch ?: providers.exec {
        commandLine("git", "rev-parse", "--abbrev-ref", "HEAD")
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim()

    return branch
        .removePrefix("refs/heads/")
        .removePrefix("refs/remotes/origin/")
        .removePrefix("origin/")
}

fun resolveEnvironment(branch: String): String = when (branch) {
    "dev" -> "DEV"
    "test" -> "TEST"
    "main" -> "PROD"
    else -> {
        logger.warn("Branch '$branch' has no environment mapping; building with DEV.")
        "DEV"
    }
}

fun buildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val currentBranch = resolveCurrentBranch()
val appEnvironment = resolveEnvironment(currentBranch)
val apiUrl = resolveHttpsApiUrl("BUPAS_API_URL")
val rsaPublicKey = resolveConfigProperty("BUPAS_RSA_PUBLIC_KEY", "")
require(rsaPublicKey.isNotBlank()) {
    "BUPAS_RSA_PUBLIC_KEY must be provided through Gradle, an environment variable, or local.properties."
}
val vMajor = resolveConfigProperty("BUPAS_VERSION_MAJOR", "1")
val vMinor = resolveConfigProperty("BUPAS_VERSION_MINOR", "0")
val builderTag = resolveConfigProperty("BUPAS_BUILDER_TAG", "local")
val useFakeData = resolveConfigProperty("BUPAS_USE_FAKE_DATA", "false")
val gitCommitBuilder = providers.exec {
    commandLine("git", "rev-list", "--count", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.map { it.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1 }
    .orElse(1)
    .get()
val fullVersionName = "$vMajor.$vMinor.$gitCommitBuilder"

android {
    namespace = "co.com.coexito.bupas"
    compileSdk = 34

    defaultConfig {
        applicationId = "co.com.coexito.bupas"
        minSdk = 26
        targetSdk = 34
        versionCode = gitCommitBuilder
        versionName = fullVersionName

        buildConfigField("String", "BUILDER_TAG", "\"$builderTag\"")
        buildConfigField("int", "VERSION_BUILDER", "$gitCommitBuilder")
        buildConfigField("Boolean", "USE_FAKE_DATA", if (appEnvironment == "PROD") "false" else useFakeData)
        buildConfigField("String", "ENVIRONMENT", buildConfigString(appEnvironment))
        buildConfigField("String", "API_BASE_URL", buildConfigString(apiUrl))
        buildConfigField("String", "RSA_PUBLIC_KEY", buildConfigString(rsaPublicKey))
        applicationIdSuffix = when (appEnvironment) {
            "DEV" -> ".dev"
            "TEST" -> ".test"
            else -> null
        }
        versionNameSuffix = when (appEnvironment) {
            "DEV" -> "-dev"
            "TEST" -> "-test"
            else -> ""
        }
        resValue(
            "string",
            "app_name",
            when (appEnvironment) {
                "DEV" -> "BUPAS Dev"
                "TEST" -> "BUPAS Test"
                else -> "BUPAS"
            }
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        resourceConfigurations += listOf("es")
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

base {
    archivesName.set("app-bupas-v$fullVersionName-$builderTag")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlin.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.sqlcipher.android)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
