package co.com.coexito.bupas.feature.auth.data.repository

import co.com.coexito.bupas.core.security.JwtTokenDecoder
import co.com.coexito.bupas.core.security.PasswordEncryptor
import co.com.coexito.bupas.core.security.RsaPasswordEncryptor
import co.com.coexito.bupas.feature.auth.data.local.SessionLocalDataSource
import co.com.coexito.bupas.feature.auth.data.remote.AuthApiService
import co.com.coexito.bupas.feature.auth.data.remote.AuthResponseDto
import co.com.coexito.bupas.feature.auth.data.remote.FakeAuthApiService
import co.com.coexito.bupas.feature.auth.data.remote.LoginRequestDto
import co.com.coexito.bupas.feature.auth.data.remote.LogoutRequestDto
import co.com.coexito.bupas.feature.auth.data.remote.PasswordRecoveryRequestDto
import co.com.coexito.bupas.feature.auth.data.remote.PasswordRecoveryResponseDto
import co.com.coexito.bupas.feature.auth.data.remote.RefreshTokenRequestDto
import co.com.coexito.bupas.feature.auth.data.remote.ResetPasswordRequestDto
import co.com.coexito.bupas.feature.auth.data.remote.ResetPasswordResponseDto
import co.com.coexito.bupas.feature.auth.data.remote.VerifyTwoFactorRequestDto
import co.com.coexito.bupas.feature.auth.domain.model.AuthException
import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.UserSession
import java.io.IOException
import java.security.KeyPairGenerator
import java.util.Base64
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
    fun `RsaPasswordEncryptor produce texto cifrado y no conserva la contrasena`() {
        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048)
        val publicKey = keyPairGenerator.generateKeyPair().public
        val publicKeyBase64 = Base64.getEncoder().encodeToString(publicKey.encoded)
        val encryptor = RsaPasswordEncryptor(publicKeyBase64)
        val encrypted = encryptor.encrypt("test-password")

        assertTrue(encrypted.isNotBlank())
        assertNotEquals("test-password", encrypted)
        assertEquals(256, Base64.getDecoder().decode(encrypted).size)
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
        assertTrue(sentLoginPassword.isNotBlank())

        val verifyResult = repo.verifyTwoFactorCode("conductor.bupas", "123456", "Coexito2026*")
        assertTrue(verifyResult.isSuccess)
        val sentVerifyPassword = requireNotNull(capturedVerify?.password)
        assertNotEquals("Coexito2026*", sentVerifyPassword)
        assertTrue(sentVerifyPassword.isNotBlank())

        val resetResult = repo.resetPassword("conductor.bupas", "123456", "NuevaClave2026*")
        assertTrue(resetResult.isSuccess)
        val sentResetPassword = requireNotNull(capturedReset?.newPassword)
        assertNotEquals("NuevaClave2026*", sentResetPassword)
        assertTrue(sentResetPassword.isNotBlank())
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
                    VerifyTwoFactorRequestDto(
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
