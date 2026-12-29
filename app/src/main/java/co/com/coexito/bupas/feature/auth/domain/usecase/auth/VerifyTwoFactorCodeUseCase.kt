package co.com.coexito.bupas.feature.auth.domain.usecase.auth

import co.com.coexito.bupas.feature.auth.domain.model.AuthException
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Caso de uso para verificar el código de 6 dígitos de Doble Autenticación (2FA) contra
 * `/v2/verify-2fa` enviando `username`, `password` (cifrada con RSA) y `code`,
 * homologado con `Login.submitTwoFactor` de `BupasFrontend` (HU-001).
 */
class VerifyTwoFactorCodeUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        username: String,
        code: String,
        isTimerExpired: Boolean = false,
        password: String = ""
    ): Result<UserSession> {
        if (isTimerExpired) {
            return Result.failure(AuthException.ExpiredTwoFactorCode())
        }
        val cleanCode = code.trim()
        if (cleanCode.isBlank()) {
            return Result.failure(AuthException.RequiredFieldMissing)
        }
        val isSixDigits = cleanCode.length == TwoFactorChallenge.TWO_FACTOR_CODE_LENGTH &&
            cleanCode.all { it.isDigit() }
        if (!isSixDigits) {
            return Result.failure(AuthException.InvalidTwoFactorCode())
        }
        return authRepository.verifyTwoFactorCode(
            username = username.trim(),
            code = cleanCode,
            password = password
        )
    }
}
