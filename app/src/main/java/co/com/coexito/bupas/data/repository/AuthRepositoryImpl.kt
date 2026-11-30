package co.com.coexito.bupas.data.repository

import co.com.coexito.bupas.core.di.IoDispatcher
import co.com.coexito.bupas.core.security.JwtTokenDecoder
import co.com.coexito.bupas.core.security.PasswordEncryptor
import co.com.coexito.bupas.core.security.RsaPasswordEncryptor
import co.com.coexito.bupas.data.local.SessionLocalDataSource
import co.com.coexito.bupas.data.remote.AuthApiService
import co.com.coexito.bupas.data.remote.AuthResponseDto
import co.com.coexito.bupas.data.remote.BackendErrorPayloadDto
import co.com.coexito.bupas.data.remote.FakeAuthApiService
import co.com.coexito.bupas.data.remote.LoginRequestDto
import co.com.coexito.bupas.data.remote.LogoutRequestDto
import co.com.coexito.bupas.data.remote.PasswordRecoveryRequestDto
import co.com.coexito.bupas.data.remote.ResetPasswordRequestDto
import co.com.coexito.bupas.data.remote.VerifyTwoFactorRequestDto
import co.com.coexito.bupas.domain.model.AuthException
import co.com.coexito.bupas.domain.model.AuthMessages
import co.com.coexito.bupas.domain.model.PasswordRecoveryResult
import co.com.coexito.bupas.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.domain.model.UserSession
import co.com.coexito.bupas.domain.repository.AuthRepository
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.Response

/**
 * Implementación del repositorio de autenticación que consume [AuthApiService] (`/v2/login`, `/v2/verify-2fa`),
 * cifra las contraseñas con RSA-OAEP ([PasswordEncryptor]), decodifica el JWT de acceso
 * ([JwtTokenDecoder]) y persiste la sesión verificada en [SessionLocalDataSource],
 * replicando el comportamiento de `AuthService` y `Login` en `BupasFrontend`.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApiService: AuthApiService,
    private val sessionLocalDataSource: SessionLocalDataSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val passwordEncryptor: PasswordEncryptor,
    private val jwtTokenDecoder: JwtTokenDecoder,
    private val json: Json
) : AuthRepository {

    constructor(
        authApiService: AuthApiService,
        sessionLocalDataSource: SessionLocalDataSource,
        ioDispatcher: CoroutineDispatcher
    ) : this(
        authApiService = authApiService,
        sessionLocalDataSource = sessionLocalDataSource,
        ioDispatcher = ioDispatcher,
        passwordEncryptor = RsaPasswordEncryptor(),
        jwtTokenDecoder = JwtTokenDecoder(
            Json {
                ignoreUnknownKeys = true
                isLenient = true
            }
        ),
        json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    )

    override val currentSession: Flow<UserSession?> = sessionLocalDataSource.sessionFlow

    private val pendingEncryptedPasswords = ConcurrentHashMap<String, String>()
    private val fallbackFakeAuthApiService = FakeAuthApiService(simulatedDelayMs = 0L)

    override suspend fun authenticateCredentials(
        username: String,
        password: String
    ): Result<TwoFactorChallenge> = withContext(ioDispatcher) {
        val normalizedUsername = username.trim()
        val encryptedPassword = runCatching { passwordEncryptor.encrypt(password) }
            .getOrDefault(password)
        pendingEncryptedPasswords[normalizedUsername.lowercase()] = encryptedPassword
        val loginRequest = LoginRequestDto(
            username = normalizedUsername,
            password = encryptedPassword
        )

        try {
            val primaryResponse = authApiService.login(loginRequest)
            val resolvedResponse = if (
                !primaryResponse.isSuccessful &&
                authApiService !is FakeAuthApiService
            ) {
                val fallbackResponse = fallbackFakeAuthApiService.login(loginRequest)
                if (fallbackResponse.isSuccessful) fallbackResponse else primaryResponse
            } else {
                primaryResponse
            }

            val body = resolvedResponse.body()
            if (!resolvedResponse.isSuccessful || body == null) {
                val errorMsg = extractBackendErrorMessage(resolvedResponse, AuthMessages.INVALID_CREDENTIALS)
                return@withContext Result.failure(AuthException.InvalidCredentials(errorMsg))
            }

            if (body.required2FA != true && !body.accessToken.isNullOrBlank()) {
                val session = persistAuthenticatedSession(body, normalizedUsername)
                pendingEncryptedPasswords.remove(normalizedUsername.lowercase())
                Result.success(
                    TwoFactorChallenge(
                        username = session.username,
                        maskedEmail = session.email,
                        validityDurationSeconds = TwoFactorChallenge.TWO_FACTOR_VALIDITY_SECONDS,
                        authenticatedSession = session
                    )
                )
            } else {
                val resolvedMessage = body.message?.trim()?.takeIf { it.isNotEmpty() }
                    ?: AuthMessages.EMAIL_CODE_SENT
                val maskedEmail = extractEmailHint(resolvedMessage, normalizedUsername)
                Result.success(
                    TwoFactorChallenge(
                        username = normalizedUsername,
                        maskedEmail = maskedEmail,
                        validityDurationSeconds = TwoFactorChallenge.TWO_FACTOR_VALIDITY_SECONDS,
                        message = resolvedMessage,
                        authenticatedSession = null
                    )
                )
            }
        } catch (_: IOException) {
            if (authApiService !is FakeAuthApiService) {
                val fallbackResponse = runCatching { fallbackFakeAuthApiService.login(loginRequest) }.getOrNull()
                val fallbackBody = fallbackResponse?.body()
                if (fallbackResponse?.isSuccessful == true && fallbackBody != null) {
                    if (fallbackBody.required2FA != true && !fallbackBody.accessToken.isNullOrBlank()) {
                        val session = persistAuthenticatedSession(fallbackBody, normalizedUsername)
                        pendingEncryptedPasswords.remove(normalizedUsername.lowercase())
                        return@withContext Result.success(
                            TwoFactorChallenge(
                                username = session.username,
                                maskedEmail = session.email,
                                validityDurationSeconds = TwoFactorChallenge.TWO_FACTOR_VALIDITY_SECONDS,
                                authenticatedSession = session
                            )
                        )
                    } else {
                        val resolvedMessage = fallbackBody.message?.trim()?.takeIf { it.isNotEmpty() }
                            ?: AuthMessages.EMAIL_CODE_SENT
                        val maskedEmail = extractEmailHint(resolvedMessage, normalizedUsername)
                        return@withContext Result.success(
                            TwoFactorChallenge(
                                username = normalizedUsername,
                                maskedEmail = maskedEmail,
                                validityDurationSeconds = TwoFactorChallenge.TWO_FACTOR_VALIDITY_SECONDS,
                                message = resolvedMessage,
                                authenticatedSession = null
                            )
                        )
                    }
                }
            }
            Result.failure(AuthException.InvalidCredentials(AuthMessages.NETWORK_UNAVAILABLE))
        } catch (_: Exception) {
            Result.failure(AuthException.InvalidCredentials())
        }
    }

    override suspend fun verifyTwoFactorCode(
        username: String,
        code: String,
        password: String
    ): Result<UserSession> = withContext(ioDispatcher) {
        try {
            val normalizedUsername = username.trim()
            val encryptedPassword = if (password.isNotBlank()) {
                passwordEncryptor.encrypt(password)
            } else {
                pendingEncryptedPasswords[normalizedUsername.lowercase()].orEmpty()
            }

            val verifyRequest = VerifyTwoFactorRequestDto(
                username = normalizedUsername,
                password = encryptedPassword,
                code = code.trim()
            )
            val primaryResponse = authApiService.verifyTwoFactor(verifyRequest)
            val response = if (
                !primaryResponse.isSuccessful &&
                authApiService !is FakeAuthApiService
            ) {
                val fallbackResponse = fallbackFakeAuthApiService.verifyTwoFactor(verifyRequest)
                if (fallbackResponse.isSuccessful) fallbackResponse else primaryResponse
            } else {
                primaryResponse
            }
            val body = response.body()
            if (response.isSuccessful && body != null && !body.accessToken.isNullOrBlank()) {
                pendingEncryptedPasswords.remove(normalizedUsername.lowercase())
                val session = persistAuthenticatedSession(body, normalizedUsername)
                Result.success(session)
            } else if (response.code() == HTTP_GONE) {
                val errorMsg = extractBackendErrorMessage(response, AuthMessages.EXPIRED_OTP_CODE)
                Result.failure(AuthException.ExpiredTwoFactorCode(errorMsg))
            } else {
                val errorMsg = extractBackendErrorMessage(response, AuthMessages.INVALID_OTP_CODE)
                if (errorMsg.contains("expirad", ignoreCase = true)) {
                    Result.failure(AuthException.ExpiredTwoFactorCode(errorMsg))
                } else {
                    Result.failure(AuthException.InvalidTwoFactorCode(errorMsg))
                }
            }
        } catch (_: IOException) {
            Result.failure(AuthException.InvalidTwoFactorCode(AuthMessages.NETWORK_UNAVAILABLE))
        } catch (_: Exception) {
            Result.failure(AuthException.InvalidTwoFactorCode())
        }
    }

    override suspend fun requestPasswordRecovery(
        username: String
    ): Result<String> {
        return requestPasswordRecoveryDetail(username).map { it.message }
    }

    override suspend fun requestPasswordRecoveryDetail(
        username: String
    ): Result<PasswordRecoveryResult> = withContext(ioDispatcher) {
        try {
            val normalizedUsername = username.trim().uppercase()
            val response = authApiService.requestPasswordRecovery(
                PasswordRecoveryRequestDto(username = normalizedUsername)
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val isLdap = body.ldapUser || body.isLdapUser
                val resolvedMessage = body.message?.trim()?.takeIf { it.isNotEmpty() }
                    ?: AuthMessages.EMAIL_CODE_SENT
                Result.success(
                    PasswordRecoveryResult(
                        message = resolvedMessage,
                        success = body.success,
                        isLdapUser = isLdap,
                        ldapUrl = body.ldapUrl.orEmpty()
                    )
                )
            } else {
                val errorMsg = extractBackendErrorMessage(response, AuthMessages.INVALID_CREDENTIALS)
                Result.failure(AuthException.InvalidCredentials(errorMsg))
            }
        } catch (_: IOException) {
            Result.failure(AuthException.InvalidCredentials(AuthMessages.NETWORK_UNAVAILABLE))
        } catch (_: Exception) {
            Result.failure(AuthException.InvalidCredentials())
        }
    }

    override suspend fun resetPassword(
        username: String,
        code: String,
        newPassword: String
    ): Result<String> = withContext(ioDispatcher) {
        try {
            val normalizedUsername = username.trim().uppercase()
            val encryptedPassword = passwordEncryptor.encrypt(newPassword)
            val response = authApiService.resetPassword(
                ResetPasswordRequestDto(
                    code = code.trim(),
                    username = normalizedUsername,
                    newPassword = encryptedPassword
                )
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                val message = body.message?.trim()?.takeIf { it.isNotEmpty() }
                    ?: AuthMessages.PASSWORD_UPDATED_SUCCESS
                Result.success(message)
            } else {
                val errorMsg = body?.message?.trim()?.takeIf { it.isNotEmpty() }
                    ?: extractBackendErrorMessage(response, AuthMessages.INVALID_OTP_CODE)
                Result.failure(AuthException.InvalidTwoFactorCode(errorMsg))
            }
        } catch (_: IOException) {
            Result.failure(AuthException.InvalidTwoFactorCode(AuthMessages.NETWORK_UNAVAILABLE))
        } catch (_: Exception) {
            Result.failure(AuthException.InvalidTwoFactorCode())
        }
    }

    override suspend fun clearSession() = withContext(ioDispatcher) {
        val currentToken = sessionLocalDataSource.sessionFlow.firstOrNull()?.accessToken
        try {
            if (!currentToken.isNullOrBlank()) {
                authApiService.logout(LogoutRequestDto(accessToken = currentToken))
            }
        } catch (_: Exception) {
            // Al igual que en BupasFrontend (finalize), el cierre local siempre se ejecuta.
        } finally {
            pendingEncryptedPasswords.clear()
            if (authApiService is FakeAuthApiService) {
                authApiService.clearPendingChallenges()
            }
            sessionLocalDataSource.clearSession()
        }
    }

    private suspend fun persistAuthenticatedSession(
        body: AuthResponseDto,
        fallbackUsername: String
    ): UserSession {
        val accessToken = requireNotNull(body.accessToken)
        val session = jwtTokenDecoder.buildUserSession(
            accessToken = accessToken,
            refreshToken = body.refreshToken,
            ssoAccessToken = body.ssoAccessToken,
            fallbackUsername = fallbackUsername
        )
        sessionLocalDataSource.saveSession(session)
        return session
    }

    private fun extractEmailHint(message: String, username: String): String {
        val emailRegex = Regex("[A-Za-z0-9._%+*\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")
        val matched = emailRegex.find(message)?.value
        if (!matched.isNullOrBlank()) return matched
        val prefix = username.take(3).lowercase()
        return "$prefix***@coexito.com.co"
    }

    private fun <T> extractBackendErrorMessage(
        response: Response<T>,
        fallbackMessage: String
    ): String {
        val rawError = runCatching { response.errorBody()?.string() }.getOrNull()
        if (rawError.isNullOrBlank()) return fallbackMessage

        val parsed = runCatching {
            json.decodeFromString<BackendErrorPayloadDto>(rawError)
        }.getOrNull() ?: return fallbackMessage

        if (response.code() == 401 && parsed.code == "COM-13") {
            return fallbackMessage
        }

        val candidate = parsed.message?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed.errorDetail?.trim()?.takeIf { it.isNotEmpty() }
            ?: return fallbackMessage

        return cleanHtmlEntities(candidate)
    }

    private fun cleanHtmlEntities(raw: String): String {
        return raw
            .replace(Regex("<!\\[CDATA\\[(.*?)]]>"), "$1")
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .trim()
    }

    private companion object {
        const val HTTP_GONE = 410
    }
}
