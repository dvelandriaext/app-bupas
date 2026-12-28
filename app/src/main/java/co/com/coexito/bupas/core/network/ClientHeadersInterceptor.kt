package co.com.coexito.bupas.core.network

import android.content.Context
import java.util.UUID
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Interceptor HTTP homologado con `clientHeadersInterceptor` de `BupasFrontend`
 * y `HybridBearerAuthenticationFilter` de `BupasBackend`.
 * Adjunta `X-Client-Channel`, `X-Device-Id` persistente y `X-App-Version` en todas
 * las peticiones protegidas `/v1/` (excluyendo `/v1/interno/`).
 */
class ClientHeadersInterceptor internal constructor(
    private val deviceIdProvider: () -> String,
    appVersion: String
) : Interceptor {

    constructor(
        context: Context,
        appVersion: String
    ) : this(
        deviceIdProvider = { resolveOrCreateDeviceId(context) },
        appVersion = appVersion
    )

    private val normalizedAppVersion: String = appVersion
        .trim()
        .ifBlank { FALLBACK_APP_VERSION }
        .take(MAX_APP_VERSION_LENGTH)

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestPath = originalRequest.url.encodedPath

        if (!requiresClientSessionHeaders(requestPath)) {
            return chain.proceed(originalRequest)
        }

        val resolvedDeviceId = deviceIdProvider()
            .trim()
            .ifBlank { generateDeviceId() }
            .take(MAX_DEVICE_ID_LENGTH)

        val updatedRequest = originalRequest.newBuilder()
            .applyMissingHeaderIfAbsent(originalRequest, HEADER_CLIENT_CHANNEL, CLIENT_CHANNEL_MOBILE_ANDROID)
            .applyMissingHeaderIfAbsent(originalRequest, HEADER_DEVICE_ID, resolvedDeviceId)
            .applyMissingHeaderIfAbsent(originalRequest, HEADER_APP_VERSION, normalizedAppVersion)
            .build()

        return chain.proceed(updatedRequest)
    }

    private fun Request.Builder.applyMissingHeaderIfAbsent(
        original: Request,
        name: String,
        value: String
    ): Request.Builder {
        return if (original.header(name).isNullOrBlank()) header(name, value) else this
    }

    companion object {
        const val HEADER_CLIENT_CHANNEL = "X-Client-Channel"
        const val HEADER_DEVICE_ID = "X-Device-Id"
        const val HEADER_APP_VERSION = "X-App-Version"
        const val CLIENT_CHANNEL_MOBILE_ANDROID = "MOBILE_ANDROID"

        private const val PREFS_NAME = "bupas_client_headers"
        private const val KEY_DEVICE_ID = "client_device_id"
        private const val MAX_DEVICE_ID_LENGTH = 100
        private const val MAX_APP_VERSION_LENGTH = 30
        private const val FALLBACK_APP_VERSION = "1.0.0"

        @Volatile
        private var cachedDeviceId: String? = null

        private fun requiresClientSessionHeaders(requestPath: String): Boolean {
            return requestPath.contains("/v1/", ignoreCase = true) &&
                !requestPath.contains("/v1/interno/", ignoreCase = true)
        }

        private fun resolveOrCreateDeviceId(context: Context): String {
            cachedDeviceId?.let { return it }
            synchronized(this) {
                cachedDeviceId?.let { return it }
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val existing = prefs.getString(KEY_DEVICE_ID, null)?.trim()
                val resolved = if (!existing.isNullOrBlank() && existing.length <= MAX_DEVICE_ID_LENGTH) {
                    existing
                } else {
                    generateDeviceId().also { generated ->
                        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
                    }
                }
                cachedDeviceId = resolved
                return resolved
            }
        }

        private fun generateDeviceId(): String {
            return "android-${UUID.randomUUID()}".take(MAX_DEVICE_ID_LENGTH)
        }
    }
}
