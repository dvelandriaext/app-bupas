package co.com.coexito.bupas.domain.model

/**
 * Roles autorizados dentro de la plataforma de Logística Reversiva BUPAS (HU-001).
 */
enum class BupasUserRole(val displayName: String) {
    CONDUCTOR("Conductor"),
    EJECUTIVO_COMERCIAL("Ejecutivo Comercial"),
    GERENTE_VENTAS("Gerente de Ventas"),
    COORDINADOR_LOGISTICO("Coordinador Logístico"),
    ADMINISTRADOR("Administrador")
}

/**
 * Mensajes oficiales de validación y error definidos en los criterios de aceptación de la HU-001
 * y homologados con `BupasFrontend`.
 */
object AuthMessages {
    const val REQUIRED_FIELD = "Campo requerido"
    const val INVALID_CREDENTIALS = "Usuario o contraseña inválido."
    const val EMAIL_CODE_SENT = "Se ha enviado un código de verificación a su correo electrónico"
    const val TWO_FACTOR_REQUIRED_DEFAULT = "Se requiere autenticación doble factor."
    const val INVALID_OTP_CODE = "Código de verificación incorrecto"
    const val EXPIRED_OTP_CODE = "El Código de verificación ha expirado"
    const val PASSWORD_MISMATCH = "Las contraseñas no coinciden"
    const val PASSWORD_UPDATED_SUCCESS = "Tu contraseña ha sido actualizada correctamente"
    const val NETWORK_UNAVAILABLE = "No se logró realizar la petición al servicio, verifique su conexión."
}

/**
 * Sesión autenticada del usuario BUPAS (HU-001), homologada con los tokens emitidos por
 * `/v2/login` y `/v2/verify-2fa` de BupasBackend.
 */
data class UserSession(
    val userId: String,
    val username: String,
    val fullName: String,
    val email: String,
    val role: BupasUserRole,
    val cedi: String,
    val accessToken: String,
    val isTwoFactorVerified: Boolean,
    val refreshToken: String = "",
    val ssoAccessToken: String = "",
    val effectiveRoles: Set<BupasUserRole> = setOf(role)
)

/**
 * Reto de Doble Autenticación (2FA) generado tras validar credenciales en Central de Accesos (HU-001).
 * El código numérico de 6 dígitos enviado al correo tiene una vigencia estricta de 3 minutos (180 s).
 */
data class TwoFactorChallenge(
    val username: String,
    val maskedEmail: String,
    val validityDurationSeconds: Int = TWO_FACTOR_VALIDITY_SECONDS,
    val message: String = AuthMessages.EMAIL_CODE_SENT,
    val authenticatedSession: UserSession? = null
) {
    val requiresTwoFactor: Boolean
        get() = authenticatedSession == null

    companion object {
        const val TWO_FACTOR_VALIDITY_SECONDS: Int = 180
        const val TWO_FACTOR_CODE_LENGTH: Int = 6
    }
}

/**
 * Resultado de la solicitud de recuperación de contraseña (`/v2/forgot-password`),
 * homologado con `PasswordRecovery` de `BupasFrontend`.
 */
data class PasswordRecoveryResult(
    val message: String,
    val success: Boolean = true,
    val isLdapUser: Boolean = false,
    val ldapUrl: String = ""
)

/**
 * Excepciones tipadas de negocio para el flujo de autenticación y 2FA (HU-001).
 */
sealed class AuthException(override val message: String) : Exception(message) {
    data object RequiredFieldMissing : AuthException(AuthMessages.REQUIRED_FIELD)
    class InvalidCredentials(
        customMessage: String = AuthMessages.INVALID_CREDENTIALS
    ) : AuthException(customMessage)
    class InvalidTwoFactorCode(
        customMessage: String = AuthMessages.INVALID_OTP_CODE
    ) : AuthException(customMessage)
    class ExpiredTwoFactorCode(
        customMessage: String = AuthMessages.EXPIRED_OTP_CODE
    ) : AuthException(customMessage)
}
