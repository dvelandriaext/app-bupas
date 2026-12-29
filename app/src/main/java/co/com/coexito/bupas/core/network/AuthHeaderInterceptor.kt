package co.com.coexito.bupas.core.network

import co.com.coexito.bupas.core.di.ApplicationScope
import co.com.coexito.bupas.core.security.SessionTokenProvider
import co.com.coexito.bupas.domain.shared.SessionInvalidator
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor HTTP homologado con `authInterceptor` de `BupasFrontend`.
 * Adjunta `Authorization: Bearer <accessToken>` a las peticiones protegidas y omite
 * los endpoints públicos de autenticación (`/v2/login`, `/v2/verify-2fa`, etc.).
 */
@Singleton
class AuthHeaderInterceptor @Inject constructor(
    private val sessionInvalidator: SessionInvalidator,
    private val sessionTokenProvider: SessionTokenProvider,
    @param:ApplicationScope private val applicationScope: CoroutineScope
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestPath = originalRequest.url.encodedPath

        val isPublicAuthRequest = isPublicAuthRequest(requestPath)
        val currentToken = sessionTokenProvider.currentAccessToken()
        val outgoingRequest = if (
            !isPublicAuthRequest &&
            originalRequest.header(HEADER_AUTHORIZATION) == null &&
            !currentToken.isNullOrBlank()
        ) {
            originalRequest.newBuilder()
                .header(HEADER_AUTHORIZATION, "$BEARER_PREFIX$currentToken")
                .build()
        } else {
            originalRequest
        }

        val response = chain.proceed(outgoingRequest)
        if (response.code == HTTP_UNAUTHORIZED && !isPublicAuthRequest) {
            sessionTokenProvider.invalidate()
            applicationScope.launch {
                sessionInvalidator.clearSession()
            }
        }
        return response
    }

    private fun isPublicAuthRequest(requestPath: String): Boolean =
        requestPath.split('/').any { segment ->
            segment.lowercase() in PUBLIC_AUTH_SEGMENTS
        }

    companion object {
        private const val HEADER_AUTHORIZATION = "Authorization"
        private const val BEARER_PREFIX = "Bearer "
        private const val HTTP_UNAUTHORIZED = 401

        private val PUBLIC_AUTH_SEGMENTS = setOf(
            "login",
            "logout",
            "refresh",
            "password-recovery",
            "forgot-password",
            "reset-password",
            "verify-2fa",
            "single-sign-on"
        )
    }
}
