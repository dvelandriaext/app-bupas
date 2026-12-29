package co.com.coexito.bupas.core.di

import android.content.Context
import android.os.Build
import android.util.Log
import co.com.coexito.bupas.BuildConfig
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.core.network.AccessDeniedInterceptor
import co.com.coexito.bupas.core.network.ApiResultUnwrapInterceptor
import co.com.coexito.bupas.core.network.AuthHeaderInterceptor
import co.com.coexito.bupas.core.network.ClientHeadersInterceptor
import co.com.coexito.bupas.core.network.HttpTraceInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val CONNECT_TIMEOUT_SECONDS = 30L
    private const val READ_TIMEOUT_SECONDS = 120L
    private const val WRITE_TIMEOUT_SECONDS = 60L
    private const val CALL_TIMEOUT_SECONDS = 135L

    @Provides
    @Singleton
    fun provideEnvironmentConfig(): EnvironmentConfig {
        val env = AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT)
        val normalizedUrl = EnvironmentConfig.normalizeApiBaseUrl(
            rawUrl = BuildConfig.API_BASE_URL,
            isEmulator = isAndroidEmulator()
        )
        return EnvironmentConfig(
            environment = env,
            apiBaseUrl = normalizedUrl,
            rsaPublicKey = BuildConfig.RSA_PUBLIC_KEY,
            useFakeData = BuildConfig.USE_FAKE_DATA,
            isHttpLoggingEnabled = BuildConfig.DEBUG && !env.isProduction
        )
    }

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
        environmentConfig: EnvironmentConfig,
        accessDeniedInterceptor: AccessDeniedInterceptor,
        authHeaderInterceptor: AuthHeaderInterceptor,
        apiResultUnwrapInterceptor: ApiResultUnwrapInterceptor,
        httpTraceInterceptor: HttpTraceInterceptor
    ): OkHttpClient {
        val clientHeadersInterceptor = ClientHeadersInterceptor(
            context = context,
            appVersion = BuildConfig.VERSION_NAME
        )
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            Log.d("OkHttp", message)
        }.apply {
            redactHeader("Authorization")
            redactHeader("SSO-Access-Token")
            level = HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(accessDeniedInterceptor)
            .addInterceptor(clientHeadersInterceptor)
            .addInterceptor(authHeaderInterceptor)
            .addInterceptor(apiResultUnwrapInterceptor)
            .addInterceptor(loggingInterceptor)
            .apply {
                if (environmentConfig.isHttpLoggingEnabled) {
                    addInterceptor(httpTraceInterceptor)
                }
            }
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        environmentConfig: EnvironmentConfig,
        okHttpClient: OkHttpClient,
        json: Json
    ): Retrofit {
        val contentType = "application/json".toMediaType()
        val safeBaseUrl = EnvironmentConfig.normalizeApiBaseUrl(
            rawUrl = environmentConfig.apiBaseUrl,
            isEmulator = isAndroidEmulator()
        )
        return Retrofit.Builder()
            .baseUrl(safeBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    private fun isAndroidEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.MODEL.contains("sdk_gphone") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk_gphone") ||
            Build.PRODUCT.contains("emulator")
    }
}
