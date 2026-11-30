package co.com.coexito.bupas.core.network

import co.com.coexito.bupas.data.local.SessionLocalDataSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor HTTP homologado con `authInterceptor` de `BupasFrontend`.
 * Adjunta `Authorization: Bearer <accessToken>` a las peticiones protegidas y omite
 * los endpoints públicos de autenticación (`/v2/login`, `/v2/verify-2fa`, etc.).
 */
@Singleton
class AuthHeaderInterceptor @Inject constructor(
    private val sessionLocalDataSource: SessionLocalDataSource
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestPath = originalRequest.url.encodedPath

        val isPublicAuthRequest = PUBLIC_AUTH_SEGMENTS.any { segment ->
            requestPath.contains(segment, ignoreCase = true)
        }

        if (isPublicAuthRequest || originalRequest.header(HEADER_AUTHORIZATION) != null) {
            return chain.proceed(originalRequest)
        }

        val currentToken = runBlocking {
            sessionLocalDataSource.sessionFlow.firstOrNull()?.accessToken
        }

        val outgoingRequest = if (!currentToken.isNullOrBlank()) {
            originalRequest.newBuilder()
                .header(HEADER_AUTHORIZATION, "$BEARER_PREFIX$currentToken")
                .build()
        } else {
            originalRequest
        }

        val response = chain.proceed(outgoingRequest)
        if (response.code == HTTP_UNAUTHORIZED && shouldTriggerSessionExpiration(requestPath)) {
            runBlocking {
                sessionLocalDataSource.clearSession()
            }
        }
        return response
    }

    private fun shouldTriggerSessionExpiration(requestPath: String): Boolean {
        return AUTH_EXEMPT_SEGMENTS.none { segment ->
            requestPath.contains(segment, ignoreCase = true)
        }
    }

    companion object {
        private const val HEADER_AUTHORIZATION = "Authorization"
        private const val BEARER_PREFIX = "Bearer "
        private const val HTTP_UNAUTHORIZED = 401

        private val PUBLIC_AUTH_SEGMENTS = listOf(
            "login",
            "logout",
            "refresh",
            "password-recovery",
            "forgot-password",
            "reset-password",
            "verify-2fa",
            "single-sign-on"
        )

        private val AUTH_EXEMPT_SEGMENTS = PUBLIC_AUTH_SEGMENTS + "logout"
    }
}
