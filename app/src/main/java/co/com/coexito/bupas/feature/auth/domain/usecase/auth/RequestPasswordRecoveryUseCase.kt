package co.com.coexito.bupas.feature.auth.domain.usecase.auth

import co.com.coexito.bupas.feature.auth.domain.model.AuthException
import co.com.coexito.bupas.feature.auth.domain.model.PasswordRecoveryResult
import co.com.coexito.bupas.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Caso de uso para solicitar código de recuperación de contraseña contra `/v2/forgot-password`
 * desde la pantalla "¿Olvidaste tu contraseña?", homologado con `PasswordRecovery.requestCode`
 * de `BupasFrontend` (HU-001).
 */
class RequestPasswordRecoveryUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(username: String): Result<String> {
        val sanitizedUser = username.trim()
        if (sanitizedUser.isBlank()) {
            return Result.failure(AuthException.RequiredFieldMissing)
        }
        return authRepository.requestPasswordRecovery(sanitizedUser)
    }

    suspend fun executeDetail(username: String): Result<PasswordRecoveryResult> {
        val sanitizedUser = username.trim()
        if (sanitizedUser.isBlank()) {
            return Result.failure(AuthException.RequiredFieldMissing)
        }
        return authRepository.requestPasswordRecoveryDetail(sanitizedUser)
    }
}
