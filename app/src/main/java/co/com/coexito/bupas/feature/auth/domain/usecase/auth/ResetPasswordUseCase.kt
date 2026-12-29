package co.com.coexito.bupas.feature.auth.domain.usecase.auth

import co.com.coexito.bupas.feature.auth.domain.model.AuthException
import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Caso de uso para restablecer la contraseña contra `/v2/reset-password` con el código
 * enviado al correo y la nueva contraseña cifrada en RSA, homologado con
 * `PasswordRecovery.updatePassword` de `BupasFrontend` (HU-001).
 */
class ResetPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        username: String,
        code: String,
        newPassword: String,
        confirmPassword: String
    ): Result<String> {
        val sanitizedUser = username.trim()
        val sanitizedCode = code.trim()
        if (sanitizedUser.isBlank() || sanitizedCode.isBlank() || newPassword.isBlank()) {
            return Result.failure(AuthException.RequiredFieldMissing)
        }
        if (newPassword != confirmPassword) {
            return Result.failure(AuthException.InvalidCredentials(AuthMessages.PASSWORD_MISMATCH))
        }
        return authRepository.resetPassword(
            username = sanitizedUser,
            code = sanitizedCode,
            newPassword = newPassword
        )
    }
}
