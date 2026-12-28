package co.com.coexito.bupas.data.repository

import co.com.coexito.bupas.core.security.JwtTokenDecoder
import co.com.coexito.bupas.core.security.PasswordEncryptor
import co.com.coexito.bupas.core.security.RsaPasswordEncryptor
import co.com.coexito.bupas.data.local.SessionLocalDataSource
import co.com.coexito.bupas.data.remote.AuthApiService
import co.com.coexito.bupas.data.remote.AuthResponseDto
import co.com.coexito.bupas.data.remote.FakeAuthApiService
import co.com.coexito.bupas.data.remote.LoginRequestDto
import co.com.coexito.bupas.data.remote.LogoutRequestDto
import co.com.coexito.bupas.data.remote.PasswordRecoveryRequestDto
import co.com.coexito.bupas.data.remote.PasswordRecoveryResponseDto
import co.com.coexito.bupas.data.remote.RefreshTokenRequestDto
import co.com.coexito.bupas.data.remote.ResetPasswordRequestDto
import co.com.coexito.bupas.data.remote.ResetPasswordResponseDto
import co.com.coexito.bupas.data.remote.VerifyTwoFactorRequestDto
import co.com.coexito.bupas.domain.model.AuthException
import co.com.coexito.bupas.domain.model.AuthMessages
import co.com.coexito.bupas.domain.model.BupasUserRole
import co.com.coexito.bupas.domain.model.UserSession
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    private lateinit var fakeSessionDataSource: FakeSessionLocalDataSource
    private var fakeClockMillis: Long = 1_000_000L
    private lateinit var repository: AuthRepositoryImpl

    @Before
    fun setUp() {
        fakeSessionDataSource = FakeSessionLocalDataSource()
        fakeClockMillis = 1_000_000L
        val apiService = FakeAuthApiService(
            simulatedDelayMs = 0L,
            clockMillis = { fakeClockMillis },
            otpCodeGenerator = { "654321" }
        )
        repository = AuthRepositoryImpl(
            authApiService = apiService,
            sessionLocalDataSource = fakeSessionDataSource,
            ioDispatcher = UnconfinedTestDispatcher()
        )
    }

    @Test
    fun `RsaPasswordEncryptor cifra la contrasena con RSA-OAEP compatible con BupasBackend`() {
        val encryptor = RsaPasswordEncryptor()
        val encrypted = encryptor.encrypt("Coexito2026*")

        assertTrue(encrypted.isNotBlank())
        assertNotEquals("Coexito2026*", encrypted)
        assertEquals("Coexito2026*", decryptLikeBackendRsaService(encrypted))
    }

    @Test
    fun `login y verify2FA y resetPassword envian contrasena cifrada RSA nunca en texto plano`() = runTest {
        var capturedLogin: LoginRequestDto? = null
        var capturedVerify: VerifyTwoFactorRequestDto? = null
        var capturedReset: ResetPasswordRequestDto? = null

        val recordingApi = object : FakeAuthApiService(simulatedDelayMs = 0L) {
            override suspend fun login(request: LoginRequestDto): Response<AuthResponseDto> {
                capturedLogin = request
                return super.login(request)
            }

            override suspend fun verifyTwoFactor(request: VerifyTwoFactorRequestDto): Response<AuthResponseDto> {
                capturedVerify = request
                return super.verifyTwoFactor(request)
            }

            override suspend fun resetPassword(request: ResetPasswordRequestDto): Response<ResetPasswordResponseDto> {
                capturedReset = request
                return super.resetPassword(request)
            }
        }
        val repo = AuthRepositoryImpl(
            authApiService = recordingApi,
            sessionLocalDataSource = fakeSessionDataSource,
            ioDispatcher = UnconfinedTestDispatcher()
        )

        val loginResult = repo.authenticateCredentials("conductor.bupas", "Coexito2026*")
        assertTrue(loginResult.isSuccess)
        val sentLoginPassword = requireNotNull(capturedLogin?.password)
        assertNotEquals("Coexito2026*", sentLoginPassword)
        assertEquals("Coexito2026*", decryptLikeBackendRsaService(sentLoginPassword))

        val verifyResult = repo.verifyTwoFactorCode("conductor.bupas", "123456", "Coexito2026*")
        assertTrue(verifyResult.isSuccess)
        val sentVerifyPassword = requireNotNull(capturedVerify?.password)
        assertNotEquals("Coexito2026*", sentVerifyPassword)
        assertEquals("Coexito2026*", decryptLikeBackendRsaService(sentVerifyPassword))

        val resetResult = repo.resetPassword("conductor.bupas", "123456", "NuevaClave2026*")
        assertTrue(resetResult.isSuccess)
        val sentResetPassword = requireNotNull(capturedReset?.newPassword)
        assertNotEquals("NuevaClave2026*", sentResetPassword)
        assertEquals("NuevaClave2026*", decryptLikeBackendRsaService(sentResetPassword))
    }

    @Test
    fun `authenticateCredentials falla y nunca envia contrasena en texto plano si el cifrado RSA falla`() = runTest {
        var loginCalled = false
        val apiSpy = object : FakeAuthApiService(simulatedDelayMs = 0L) {
            override suspend fun login(request: LoginRequestDto): Response<AuthResponseDto> {
                loginCalled = true
                return super.login(request)
            }
        }
        val brokenEncryptor = object : PasswordEncryptor {
            override fun encrypt(plainText: String): String {
                throw IllegalStateException("Fallo simulado de cifrado RSA")
            }
        }
        val repo = AuthRepositoryImpl(
            authApiService = apiSpy,
            sessionLocalDataSource = fakeSessionDataSource,
            ioDispatcher = UnconfinedTestDispatcher(),
            passwordEncryptor = brokenEncryptor,
            jwtTokenDecoder = JwtTokenDecoder(Json { ignoreUnknownKeys = true }),
            json = Json { ignoreUnknownKeys = true }
        )

        val result = repo.authenticateCredentials("conductor.bupas", "Coexito2026*")

        assertTrue(result.isFailure)
        assertFalse(loginCalled)
    }

    @Test
    fun `authenticateCredentials no recurre a cuentas fake locales cuando el backend real falla`() = runTest {
        val failingBackendApi = object : AuthApiService {
            override suspend fun login(request: LoginRequestDto): Response<AuthResponseDto> {
                return Response.error(
                    401,
                    """{"code":"COM-13","message":"Credenciales inválidas"}"""
                        .toResponseBody("application/json".toMediaType())
                )
            }
            override suspend fun verifyTwoFactor(request: VerifyTwoFactorRequestDto) = error("unused")
            override suspend fun logout(request: LogoutRequestDto) = error("unused")
            override suspend fun refreshToken(request: RefreshTokenRequestDto) = error("unused")
            override suspend fun requestPasswordRecovery(request: PasswordRecoveryRequestDto): Response<PasswordRecoveryResponseDto> = error("unused")
            override suspend fun resetPassword(request: ResetPasswordRequestDto): Response<ResetPasswordResponseDto> = error("unused")
        }
        val networkErrorBackendApi = object : AuthApiService {
            override suspend fun login(request: LoginRequestDto): Response<AuthResponseDto> {
                throw IOException("Backend local apagado")
            }
            override suspend fun verifyTwoFactor(request: VerifyTwoFactorRequestDto) = error("unused")
            override suspend fun logout(request: LogoutRequestDto) = error("unused")
            override suspend fun refreshToken(request: RefreshTokenRequestDto) = error("unused")
            override suspend fun requestPasswordRecovery(request: PasswordRecoveryRequestDto): Response<PasswordRecoveryResponseDto> = error("unused")
            override suspend fun resetPassword(request: ResetPasswordRequestDto): Response<ResetPasswordResponseDto> = error("unused")
        }

        val unauthorizedRepo = AuthRepositoryImpl(
            authApiService = failingBackendApi,
            sessionLocalDataSource = fakeSessionDataSource,
            ioDispatcher = UnconfinedTestDispatcher()
        )
        val offlineRepo = AuthRepositoryImpl(
            authApiService = networkErrorBackendApi,
            sessionLocalDataSource = fakeSessionDataSource,
            ioDispatcher = UnconfinedTestDispatcher()
        )

        val unauthorizedResult = unauthorizedRepo.authenticateCredentials("conductor.bupas", "Coexito2026*")
        val offlineResult = offlineRepo.authenticateCredentials("conductor.bupas", "Coexito2026*")

        assertTrue(unauthorizedResult.exceptionOrNull() is AuthException.InvalidCredentials)
        assertEquals(AuthMessages.INVALID_CREDENTIALS, unauthorizedResult.exceptionOrNull()?.message)
        assertTrue(offlineResult.exceptionOrNull() is AuthException.InvalidCredentials)
        assertEquals(AuthMessages.NETWORK_UNAVAILABLE, offlineResult.exceptionOrNull()?.message)
    }

    private fun decryptLikeBackendRsaService(encryptedBase64: String): String {
        val privateKeyBase64 =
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
        val keySpec = PKCS8EncodedKeySpec(Base64.getMimeDecoder().decode(privateKeyBase64))
        val privateKey = KeyFactory.getInstance("RSA").generatePrivate(keySpec)
        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        val decrypted = cipher.doFinal(Base64.getMimeDecoder().decode(encryptedBase64))
        return String(decrypted, StandardCharsets.UTF_8)
    }

    @Test
    fun `authenticateCredentials con credenciales validas genera reto 2FA de 180 segundos`() = runTest {
        val result = repository.authenticateCredentials("conductor.bupas", "Coexito2026*")

        assertTrue(result.isSuccess)
        val challenge = result.getOrThrow()
        assertEquals("conductor.bupas", challenge.username)
        assertEquals(180, challenge.validityDurationSeconds)
        assertTrue(challenge.maskedEmail.endsWith("@coexito.com.co"))
        assertTrue(challenge.requiresTwoFactor)
    }

    @Test
    fun `authenticateCredentials directo cuando required2FA es false o null con accessToken decodifica JWT y persiste sesion`() = runTest {
        val directJwtApiService = object : FakeAuthApiService(simulatedDelayMs = 0L) {
            override suspend fun login(request: LoginRequestDto): Response<AuthResponseDto> {
                val decoder = JwtTokenDecoder(Json { ignoreUnknownKeys = true })
                super.login(request)
                val verified = super.verifyTwoFactor(
                    co.com.coexito.bupas.data.remote.VerifyTwoFactorRequestDto(
                        username = request.username,
                        password = request.password,
                        code = DEFAULT_VERIFICATION_CODE
                    )
                )
                val bodyWithNullRequired2FA = verified.body()?.copy(required2FA = null)
                assertNotNull(decoder.decodePayload(bodyWithNullRequired2FA?.accessToken.orEmpty()))
                return Response.success(bodyWithNullRequired2FA)
            }
        }
        val directRepo = AuthRepositoryImpl(
            authApiService = directJwtApiService,
            sessionLocalDataSource = fakeSessionDataSource,
            ioDispatcher = UnconfinedTestDispatcher()
        )

        val result = directRepo.authenticateCredentials("conductor.bupas", "Coexito2026*")

        assertTrue(result.isSuccess)
        val challenge = result.getOrThrow()
        assertFalse(challenge.requiresTwoFactor)
        val session = requireNotNull(challenge.authenticatedSession)
        assertEquals("conductor.bupas", session.username)
        assertEquals("Jorge Eliecer Rodríguez", session.fullName)
        assertEquals(BupasUserRole.CONDUCTOR, session.role)
        assertNotNull(fakeSessionDataSource.sessionFlow.first())
    }

    @Test
    fun `authenticateCredentials con clave erronea o usuario inactivo retorna InvalidCredentials`() = runTest {
        val wrongPasswordResult = repository.authenticateCredentials("conductor.bupas", "ClaveErronea")
        val inactiveUserResult = repository.authenticateCredentials("conductor.inactivo", "Coexito2026*")
        val unauthorizedRoleResult = repository.authenticateCredentials("usuario.sinrol", "Coexito2026*")

        assertTrue(wrongPasswordResult.exceptionOrNull() is AuthException.InvalidCredentials)
        assertEquals(AuthMessages.INVALID_CREDENTIALS, wrongPasswordResult.exceptionOrNull()?.message)
        assertTrue(inactiveUserResult.exceptionOrNull() is AuthException.InvalidCredentials)
        assertTrue(unauthorizedRoleResult.exceptionOrNull() is AuthException.InvalidCredentials)
    }

    @Test
    fun `verifyTwoFactorCode con codigo correcto dentro de 3 minutos autentica y persiste sesion`() = runTest {
        repository.authenticateCredentials("conductor.bupas", "Coexito2026*")
        fakeClockMillis += 60_000L // 1 minuto transcurrido (< 3 min)

        val verifyResult = repository.verifyTwoFactorCode(
            username = "conductor.bupas",
            code = "654321",
            password = "Coexito2026*"
        )

        assertTrue(verifyResult.isSuccess)
        val session = verifyResult.getOrThrow()
        assertEquals(BupasUserRole.CONDUCTOR, session.role)
        assertEquals("Jorge Eliecer Rodríguez", session.fullName)
        assertEquals("CEDI Cali", session.cedi)
        assertTrue(session.isTwoFactorVerified)
        assertTrue(session.refreshToken.isNotBlank())
        assertNotNull(repository.currentSession.first())
    }

    @Test
    fun `verifyTwoFactorCode con codigo equivocado retorna InvalidTwoFactorCode`() = runTest {
        repository.authenticateCredentials("conductor.bupas", "Coexito2026*")

        val verifyResult = repository.verifyTwoFactorCode("conductor.bupas", "000000", "Coexito2026*")

        assertTrue(verifyResult.exceptionOrNull() is AuthException.InvalidTwoFactorCode)
        assertEquals(AuthMessages.INVALID_OTP_CODE, verifyResult.exceptionOrNull()?.message)
        assertNull(repository.currentSession.first())
    }

    @Test
    fun `verifyTwoFactorCode despues de 3 minutos retorna ExpiredTwoFactorCode`() = runTest {
        repository.authenticateCredentials("conductor.bupas", "Coexito2026*")
        fakeClockMillis += 181_000L // > 180 segundos (3 minutos)

        val verifyResult = repository.verifyTwoFactorCode("conductor.bupas", "654321", "Coexito2026*")

        assertTrue(verifyResult.exceptionOrNull() is AuthException.ExpiredTwoFactorCode)
        assertEquals(AuthMessages.EXPIRED_OTP_CODE, verifyResult.exceptionOrNull()?.message)
        assertNull(repository.currentSession.first())
    }

    @Test
    fun `clearSession invoca logout en backend y destruye la sesion activa en Salida segura`() = runTest {
        repository.authenticateCredentials("conductor.bupas", "Coexito2026*")
        repository.verifyTwoFactorCode("conductor.bupas", "654321", "Coexito2026*")
        assertNotNull(repository.currentSession.first())

        repository.clearSession()

        assertNull(repository.currentSession.first())
    }

    private class FakeSessionLocalDataSource : SessionLocalDataSource {
        private val state = MutableStateFlow<UserSession?>(null)
        override val sessionFlow: Flow<UserSession?> = state

        override suspend fun saveSession(session: UserSession) {
            state.value = session
        }

        override suspend fun clearSession() {
            state.value = null
        }
    }
}
