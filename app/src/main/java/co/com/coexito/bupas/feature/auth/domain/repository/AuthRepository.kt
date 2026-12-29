package co.com.coexito.bupas.feature.auth.domain.repository

import co.com.coexito.bupas.feature.auth.domain.model.PasswordRecoveryResult
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.domain.shared.UserSession
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de dominio para autenticación con BupasBackend / Central de Accesos (`/v2/login`, `/v2/verify-2fa`),
 * verificación 2FA al correo electrónico, recuperación/actualización de contraseña y cierre
 * seguro de sesión (HU-001), homologado con `AuthService` de `BupasFrontend`.
 */
interface AuthRepository {
    val currentSession: Flow<UserSession?>

    suspend fun authenticateCredentials(
        username: String,
        password: String
    ): Result<TwoFactorChallenge>

    suspend fun verifyTwoFactorCode(
        username: String,
        code: String,
        password: String
    ): Result<UserSession>

    suspend fun requestPasswordRecovery(
        username: String
    ): Result<String>

    suspend fun requestPasswordRecoveryDetail(
        username: String
    ): Result<PasswordRecoveryResult>

    suspend fun resetPassword(
        username: String,
        code: String,
        newPassword: String
    ): Result<String>

    suspend fun clearSession()
}
