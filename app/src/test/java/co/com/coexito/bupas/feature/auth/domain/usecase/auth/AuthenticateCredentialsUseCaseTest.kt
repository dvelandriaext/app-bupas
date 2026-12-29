package co.com.coexito.bupas.feature.auth.domain.usecase.auth

import co.com.coexito.bupas.feature.auth.domain.model.PasswordRecoveryResult
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthenticateCredentialsUseCaseTest {

    @Test
    fun `normalizes username but preserves password exactly`() = runTest {
        val repository = RecordingAuthRepository()
        val useCase = AuthenticateCredentialsUseCase(repository)
        val password = "  test password  "

        val result = useCase(username = "  driver.test  ", password = password)

        assertTrue(result.isSuccess)
        assertEquals("driver.test", repository.receivedUsername)
        assertEquals(password, repository.receivedPassword)
    }

    private class RecordingAuthRepository : AuthRepository {
        override val currentSession: Flow<UserSession?> = flowOf(null)
        var receivedUsername: String? = null
        var receivedPassword: String? = null

        override suspend fun authenticateCredentials(
            username: String,
            password: String
        ): Result<TwoFactorChallenge> {
            receivedUsername = username
            receivedPassword = password
            return Result.success(TwoFactorChallenge(username = username, maskedEmail = "d***@example.invalid"))
        }

        override suspend fun verifyTwoFactorCode(
            username: String,
            code: String,
            password: String
        ): Result<UserSession> = error("Not used in this test.")

        override suspend fun requestPasswordRecovery(username: String): Result<String> =
            error("Not used in this test.")

        override suspend fun requestPasswordRecoveryDetail(
            username: String
        ): Result<PasswordRecoveryResult> = error("Not used in this test.")

        override suspend fun resetPassword(
            username: String,
            code: String,
            newPassword: String
        ): Result<String> = error("Not used in this test.")

        override suspend fun clearSession() = Unit
    }
}
