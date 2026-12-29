package co.com.coexito.bupas.feature.auth.domain.usecase.auth

import co.com.coexito.bupas.feature.auth.domain.model.AuthException
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Caso de uso para validar credenciales corporativas contra `/v2/login` en BupasBackend /
 * Central de Accesos y resolver si requiere reto 2FA de 6 dígitos o acceso directo,
 * homologado con `Login.submitCredentials` de `BupasFrontend` (HU-001).
 */
class AuthenticateCredentialsUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        username: String,
        password: String
    ): Result<TwoFactorChallenge> {
        val sanitizedUser = username.trim()
        if (sanitizedUser.isBlank() || password.isBlank()) {
            return Result.failure(AuthException.RequiredFieldMissing)
        }
        return authRepository.authenticateCredentials(
            username = sanitizedUser,
            password = password
        )
    }
}
