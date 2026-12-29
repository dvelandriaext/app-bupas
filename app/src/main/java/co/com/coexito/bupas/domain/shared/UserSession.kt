package co.com.coexito.bupas.domain.shared

/**
 * Roles autorizados dentro de la plataforma de Logística Reversiva BUPAS.
 */
enum class BupasUserRole(val displayName: String) {
    CONDUCTOR("Conductor"),
    EJECUTIVO_COMERCIAL("Ejecutivo Comercial"),
    GERENTE_VENTAS("Gerente de Ventas"),
    COORDINADOR_LOGISTICO("Coordinador Logístico"),
    ADMINISTRADOR("Administrador")
}

/**
 * Sesión autenticada que consumen las capacidades compartidas de la aplicación.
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
