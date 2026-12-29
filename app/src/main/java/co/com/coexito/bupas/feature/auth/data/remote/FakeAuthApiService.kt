package co.com.coexito.bupas.feature.auth.data.remote

import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.domain.shared.BupasUserRole
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/**
 * Simulador HTTP de [AuthApiService] homologado con los endpoints `/v2/` de `BupasBackend`
 * (`login`, `verify-2fa`, `logout`, `refresh`, `forgot-password`, `reset-password`),
 * capaz de desencriptar contraseñas RSA-OAEP o recibir texto plano en pruebas unitarias.
 */
@Singleton
open class FakeAuthApiService(
    private val simulatedDelayMs: Long = DEFAULT_NETWORK_DELAY_MS,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val otpCodeGenerator: () -> String = { DEFAULT_VERIFICATION_CODE }
) : AuthApiService {

    @Inject
    constructor() : this(
        simulatedDelayMs = DEFAULT_NETWORK_DELAY_MS,
        clockMillis = { System.currentTimeMillis() },
        otpCodeGenerator = { DEFAULT_VERIFICATION_CODE }
    )

    private val activeChallenges = ConcurrentHashMap<String, PendingTwoFactorChallenge>()
    private val activeRecoveryCodes = ConcurrentHashMap<String, String>()

    override suspend fun login(
        request: LoginRequestDto
    ): Response<AuthResponseDto> {
        simulateNetworkLatency()

        val normalizedKey = request.username.trim().lowercase()
        val account = directoryAccounts[normalizedKey]
            ?: return errorJsonResponse(HTTP_UNAUTHORIZED, AuthMessages.INVALID_CREDENTIALS)

        val plainPassword = resolvePlainPassword(request.password)
        if (!isAccountAuthorized(account, plainPassword)) {
            return errorJsonResponse(HTTP_UNAUTHORIZED, AuthMessages.INVALID_CREDENTIALS)
        }

        if (!account.requiresTwoFactor) {
            val jwtToken = buildSimulatedJwtToken(account)
            return Response.success(
                AuthResponseDto(
                    accessToken = jwtToken,
                    refreshToken = "bupas-refresh-${UUID.randomUUID()}",
                    ssoAccessToken = jwtToken,
                    required2FA = false
                )
            )
        }

        val generatedCode = otpCodeGenerator()
        val expiresAtMillis = clockMillis() + (TWO_FACTOR_VALIDITY_SECONDS * MILLIS_PER_SECOND)

        activeChallenges[normalizedKey] = PendingTwoFactorChallenge(
            account = account,
            verificationCode = generatedCode,
            expiresAtMillis = expiresAtMillis
        )

        return Response.success(
            AuthResponseDto(
                required2FA = true,
                message = AuthMessages.EMAIL_CODE_SENT
            )
        )
    }

    override suspend fun verifyTwoFactor(
        request: VerifyTwoFactorRequestDto
    ): Response<AuthResponseDto> {
        simulateNetworkLatency()

        val normalizedKey = request.username.trim().lowercase()
        val pendingChallenge = activeChallenges[normalizedKey]
            ?: return errorJsonResponse(HTTP_UNPROCESSABLE_ENTITY, AuthMessages.INVALID_OTP_CODE)

        if (clockMillis() > pendingChallenge.expiresAtMillis) {
            activeChallenges.remove(normalizedKey)
            return errorJsonResponse(HTTP_GONE, AuthMessages.EXPIRED_OTP_CODE)
        }

        val plainPassword = resolvePlainPassword(request.password)
        if (plainPassword.isNotBlank() && !isAccountAuthorized(pendingChallenge.account, plainPassword)) {
            return errorJsonResponse(HTTP_UNAUTHORIZED, AuthMessages.INVALID_CREDENTIALS)
        }

        if (request.code.trim() != pendingChallenge.verificationCode) {
            return errorJsonResponse(HTTP_UNPROCESSABLE_ENTITY, AuthMessages.INVALID_OTP_CODE)
        }

        activeChallenges.remove(normalizedKey)
        val account = pendingChallenge.account
        val jwtToken = buildSimulatedJwtToken(account)

        return Response.success(
            AuthResponseDto(
                accessToken = jwtToken,
                refreshToken = "bupas-refresh-${UUID.randomUUID()}",
                ssoAccessToken = jwtToken,
                required2FA = false
            )
        )
    }

    override suspend fun logout(
        request: LogoutRequestDto
    ): Response<Unit> {
        simulateNetworkLatency()
        return Response.success(Unit)
    }

    override suspend fun refreshToken(
        request: RefreshTokenRequestDto
    ): Response<AuthResponseDto> {
        simulateNetworkLatency()
        val account = directoryAccounts.values.first()
        val jwtToken = buildSimulatedJwtToken(account)
        return Response.success(
            AuthResponseDto(
                accessToken = jwtToken,
                refreshToken = "bupas-refresh-${UUID.randomUUID()}",
                ssoAccessToken = jwtToken
            )
        )
    }

    override suspend fun requestPasswordRecovery(
        request: PasswordRecoveryRequestDto
    ): Response<PasswordRecoveryResponseDto> {
        simulateNetworkLatency()

        val normalizedKey = request.username.trim().lowercase()
        val account = directoryAccounts[normalizedKey]
        if (account == null || !account.isActive) {
            return errorJsonResponse(HTTP_UNAUTHORIZED, AuthMessages.INVALID_CREDENTIALS)
        }

        val generatedCode = otpCodeGenerator()
        activeRecoveryCodes[normalizedKey] = generatedCode
        val masked = maskCorporateEmail(account.email)

        return Response.success(
            PasswordRecoveryResponseDto(
                message = "Se ha enviado un código de recuperación al correo electrónico registrado ($masked).",
                success = true,
                ldapUser = false,
                isLdapUser = false
            )
        )
    }

    override suspend fun resetPassword(
        request: ResetPasswordRequestDto
    ): Response<ResetPasswordResponseDto> {
        simulateNetworkLatency()

        val normalizedKey = request.username.trim().lowercase()
        val account = directoryAccounts[normalizedKey]
        if (account == null || !account.isActive) {
            return errorJsonResponse(HTTP_UNAUTHORIZED, AuthMessages.INVALID_CREDENTIALS)
        }

        val expectedCode = activeRecoveryCodes[normalizedKey] ?: DEFAULT_VERIFICATION_CODE
        if (request.code.trim() != expectedCode) {
            return errorJsonResponse(HTTP_UNPROCESSABLE_ENTITY, AuthMessages.INVALID_OTP_CODE)
        }

        val plainNewPassword = resolvePlainPassword(request.newPassword)
        if (plainNewPassword.isBlank()) {
            return errorJsonResponse(HTTP_UNPROCESSABLE_ENTITY, AuthMessages.REQUIRED_FIELD)
        }

        activeRecoveryCodes.remove(normalizedKey)
        return Response.success(
            ResetPasswordResponseDto(
                message = AuthMessages.PASSWORD_UPDATED_SUCCESS,
                success = true
            )
        )
    }

    fun clearPendingChallenges() {
        activeChallenges.clear()
        activeRecoveryCodes.clear()
    }

    private suspend fun simulateNetworkLatency() {
        if (simulatedDelayMs > 0L) {
            delay(simulatedDelayMs)
        }
    }

    private fun isAccountAuthorized(
        account: CentralAccesosAccount,
        password: String
    ): Boolean {
        val passwordMatches = account.validPasswords.contains(password)
        val hasAuthorizedRole = account.role != null
        return account.isActive && passwordMatches && hasAuthorizedRole
    }

    private fun resolvePlainPassword(rawOrEncrypted: String): String {
        val rsaPlainText = runCatching {
            val privateKeyBytes = Base64.getMimeDecoder().decode(TEST_PRIVATE_KEY_BASE64)
            val keySpec = PKCS8EncodedKeySpec(privateKeyBytes)
            val privateKey = KeyFactory.getInstance("RSA").generatePrivate(keySpec)
            val oaepParams = OAEPParameterSpec(
                "SHA-256",
                "MGF1",
                MGF1ParameterSpec.SHA1,
                PSource.PSpecified.DEFAULT
            )
            val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
            cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepParams)
            val decodedBytes = cipher.doFinal(Base64.getMimeDecoder().decode(rawOrEncrypted))
            String(decodedBytes, StandardCharsets.UTF_8)
        }.getOrNull()
        if (rsaPlainText != null) {
            return rsaPlainText
        }
        return runCatching {
            FakePasswordEncryptor.decrypt(rawOrEncrypted)
        }.getOrDefault(rawOrEncrypted)
    }

    private fun buildSimulatedJwtToken(account: CentralAccesosAccount): String {
        val headerJson = """{"alg":"HS256","typ":"JWT"}"""
        val iatSeconds = clockMillis() / MILLIS_PER_SECOND
        val expSeconds = iatSeconds + 3_600L
        val roleName = requireNotNull(account.role).name
        val payloadJson = """
            {
              "sub": "${account.username}",
              "iat": $iatSeconds,
              "exp": $expSeconds,
              "data": {
                "systems": [
                  {
                    "systemId": 1,
                    "companyId": 1,
                    "systemCode": "CODE_BUPAS",
                    "systemName": "BUPAS",
                    "companyName": "COEXITO",
                    "roles": ["$roleName"],
                    "options": [
                      {"name": "Ordenes", "accessKey": "ordenes"}
                    ]
                  }
                ],
                "user": {
                  "branchId": "${account.userId}",
                  "branchCode": "CALI",
                  "branchName": "${account.cedi}",
                  "email": "${account.email}",
                  "name": "${account.firstName}",
                  "lastname": "${account.lastName}",
                  "companyName": "COEXITO",
                  "companyId": "1"
                }
              }
            }
        """.trimIndent()
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val headerB64 = encoder.encodeToString(headerJson.toByteArray(StandardCharsets.UTF_8))
        val payloadB64 = encoder.encodeToString(payloadJson.toByteArray(StandardCharsets.UTF_8))
        val signatureB64 = encoder.encodeToString("bupas-sig-${UUID.randomUUID()}".toByteArray(StandardCharsets.UTF_8))
        return "$headerB64.$payloadB64.$signatureB64"
    }

    private fun maskCorporateEmail(email: String): String {
        val parts = email.split("@")
        if (parts.size != 2) return email
        val local = parts[0]
        val domain = parts[1]
        return "${local.take(3)}***@$domain"
    }

    private fun <T> errorJsonResponse(statusCode: Int, message: String): Response<T> {
        val payload = """{"code":"AUTH_ERR","message":"$message"}"""
        return Response.error(
            statusCode,
            payload.toResponseBody("application/json".toMediaType())
        )
    }

    private data class CentralAccesosAccount(
        val userId: String,
        val username: String,
        val firstName: String,
        val lastName: String,
        val email: String,
        val cedi: String,
        val validPasswords: Set<String>,
        val isActive: Boolean,
        val role: BupasUserRole?,
        val requiresTwoFactor: Boolean = true
    )

    private data class PendingTwoFactorChallenge(
        val account: CentralAccesosAccount,
        val verificationCode: String,
        val expiresAtMillis: Long
    )

    companion object {
        const val DEFAULT_VERIFICATION_CODE = "123456"
        private const val TWO_FACTOR_VALIDITY_SECONDS = 180
        private const val DEFAULT_NETWORK_DELAY_MS = 650L
        private const val MILLIS_PER_SECOND = 1_000L
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_GONE = 410
        private const val HTTP_UNPROCESSABLE_ENTITY = 422

        private const val TEST_PRIVATE_KEY_BASE64 =
            "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCx84nzjUmYHhjMyfdsplasvKhOgdpm" +
                "JMz1PkQPyXsB52fBWvrlu3d42aGEQlbdUmCgspD+J10egb6SUKNNogW4QHdrtJqBxUhdi8M7B9Dm" +
                "TbwSafiaVDWVy2faHjizvbcWD6M++AKkI4z8tlW4laYuxo6/3QJs/PKyEBK6kfPdPnNb4H4wdkdy" +
                "jZJmfVTf4DSUFRMZjV0xz3LiWzp0kiMqzkVcgLy3S0D8oWsRMwqHa3Du7aeKOWLT95EuW9tFJLwh" +
                "9He2i7Hq5l2ME+vrIJZVsDLjSHBakxJH9RmP+5FJQ1Ff5L6zz2fjLXNoyOmuZQ+o+J+jlh2gAI2V" +
                "BeXnBwY5AgMBAAECggEAdTrBOIdtYh8Bq3ep3hO+qdEm94EoBX5c33sDj3rl5B00BvcOrmVPkXed" +
                "pemmG+t26KZ6SlRYTg6fIviofC4uonEluvihiLgUsjuug6bkgbPYIDFbqx+qpWH4qoKaTB7BDHGE" +
                "06jC5Kre6GSeGBnN/qajx9WrEW2Z3KAmFm6sPqUZx9QQHbQumDXaiNCSVzaGhx4LonwavXg3Y+HP" +
                "+L6RWAesLwxehrto2f+q+5fXdeh5Yzmcz0LU9/K9PnYzBoUYof5xGFt2982qmC6QJQ4N7tw6PmyN" +
                "vVBn8yf1iBj5yYNv51yuFdBkqpDkTi2pjQ9TmxJ4yEcaGmSJoOLv8yGLWQKBgQDjSknzeSFyBvxts" +
                "qsqx4DMrxlkpKpnA1wpScKTuNeiqRVXu0ZDxnaEeTvkJgV/qBKZ0DVAKnMe6I43CEqX8XvwEIi+r" +
                "2AfWmInxSJsCz1P/mf0IFo8FgvVXz2XXyUvhPPRMK0uUeR5WESJeZxgaPVVdKt+WXgBmgo/VKVqH" +
                "hAgIwKBgQDIbdD7uMnMD6UxR+XIwgWxsfBK2YwWWHYInr51aJHxlytUpQIV4Ea3MSzV0iaKF1uA" +
                "OyDnruZXrxMhVkcL6tZICRPaYfKL8I8C4RXnmHW9QelOsjFWQZ84nmKeKnFCz92lYaBLQ+9yfe1F" +
                "0r+HrYeJSJp5qIQPFo+YR1i8Ens38wKBgGFTa00tfkvUf/z9N9xOp3F+PRJijHEl+C3Z3s7gpL2L" +
                "R49UqubUseVSAHpWaZ5bOvPQOy0pwDfo/xTDoSVlC1wlyFhWwoNKcaNz/6RiP7PkTWE1BU6bZh/M" +
                "85PA8yxg8wKNpGqkOIBZcqengnWqG/umxNSKvR96dY7e0SIak28fAoGBAIJpAbtnptXBsEh6cYbI" +
                "x4+xKZpqJn47nMFLGL2oBp3dMHJo0wyM2zZDJtsRW8YqIH00+9oDsRiIb7gXPS8B498HGQXVCU4I" +
                "feTvs6L3TlSQWE++Hd/z3remRqCHGR7RxXPgK74NO/WQ/huaXsjXHgMzXF+gSBzRHymD8rach9QF" +
                "AoGATH0eL1vbYF46s4x/+xOzpm6j0FOJNoZLBK7xcOZYqCLBwqlQeBZU+Ykpem3lCvjTyAlIu1EJ" +
                "qs1ak2qyZEb49+Wz+x2IDd5GYNGcaM7bfAiZp1LQcXz7kmsgIZbTCeN+nwQCgxGfVPzSveblFlgb" +
                "ERO6W9ATt89AbAotFx0LORM="

        private val directoryAccounts: Map<String, CentralAccesosAccount> = listOf(
            CentralAccesosAccount(
                userId = "DVELANDRIA_EXT",
                username = "DVELANDRIA_EXT",
                firstName = "Deiber",
                lastName = "Velandria",
                email = "dvelandria_ext21@coexito.com.co",
                cedi = "COEXITO",
                validPasswords = setOf("Coexito2352*", "Coexito2026*", "123456"),
                isActive = true,
                role = BupasUserRole.ADMINISTRADOR,
                requiresTwoFactor = false
            ),
            CentralAccesosAccount(
                userId = "USR-COND-001",
                username = "conductor.bupas",
                firstName = "Jorge Eliecer",
                lastName = "Rodríguez",
                email = "conductor.bupas@coexito.com.co",
                cedi = "CEDI Cali",
                validPasswords = setOf("Coexito2026*", "123456"),
                isActive = true,
                role = BupasUserRole.CONDUCTOR
            ),
            CentralAccesosAccount(
                userId = "USR-COND-002",
                username = "conductor",
                firstName = "Jorge Eliecer",
                lastName = "Rodríguez",
                email = "jrodriguez@coexito.com.co",
                cedi = "CEDI Cali",
                validPasswords = setOf("Coexito2026*", "123456"),
                isActive = true,
                role = BupasUserRole.CONDUCTOR
            ),
            CentralAccesosAccount(
                userId = "USR-COND-INACTIVO",
                username = "conductor.inactivo",
                firstName = "Usuario",
                lastName = "Bloqueado",
                email = "inactivo@coexito.com.co",
                cedi = "CEDI Bogotá",
                validPasswords = setOf("Coexito2026*"),
                isActive = false,
                role = BupasUserRole.CONDUCTOR
            ),
            CentralAccesosAccount(
                userId = "USR-SIN-ROL",
                username = "usuario.sinrol",
                firstName = "Usuario",
                lastName = "Sin Perfil BUPAS",
                email = "sinrol@coexito.com.co",
                cedi = "CEDI Medellín",
                validPasswords = setOf("Coexito2026*"),
                isActive = true,
                role = null
            )
        ).associateBy { it.username.lowercase() }
    }
}
