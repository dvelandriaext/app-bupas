package co.com.coexito.bupas.core.config

enum class AppEnvironment(val badgeLabel: String?) {
    DEV("DEV"),
    TEST("TEST"),
    PROD(null);

    val isProduction: Boolean
        get() = this == PROD

    companion object {
        fun fromRaw(raw: String): AppEnvironment {
            return entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true)
            } ?: DEV
        }
    }
}

data class EnvironmentConfig(
    val environment: AppEnvironment,
    val apiBaseUrl: String,
    val useFakeData: Boolean,
    val isHttpLoggingEnabled: Boolean
) {
    companion object {
        private const val EMULATOR_HOST_LOOPBACK = "10.0.2.2"
        private val LOCALHOST_REGEX = Regex("^(https?://)(localhost|127\\.0\\.0\\.1)(:\\d+)?(/.*)?$", RegexOption.IGNORE_CASE)

        /**
         * Normaliza la URL base para Retrofit garantizando que siempre finalice en `/`
         * (evitando `IllegalArgumentException: baseUrl must end in /`) y, cuando se ejecuta
         * en un emulador Android (`Pixel_Tablet`, etc.), traduce `localhost` / `127.0.0.1`
         * hacia `10.0.2.2` para alcanzar el API local de la máquina anfitriona.
         */
        fun normalizeApiBaseUrl(
            rawUrl: String,
            isEmulator: Boolean = false
        ): String {
            val trimmed = rawUrl.trim()
            val withTrailingSlash = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
            if (!isEmulator) {
                return withTrailingSlash
            }
            return LOCALHOST_REGEX.replace(withTrailingSlash) { matchResult ->
                val scheme = matchResult.groupValues[1]
                val port = matchResult.groupValues[3]
                val path = matchResult.groupValues[4]
                "$scheme$EMULATOR_HOST_LOOPBACK$port$path"
            }
        }
    }
}
