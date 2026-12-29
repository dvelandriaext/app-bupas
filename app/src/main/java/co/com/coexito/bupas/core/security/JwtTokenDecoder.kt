package co.com.coexito.bupas.core.security

import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.UserSession
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Decodificador de JWT de Central de Accesos / BupasBackend, homologado con
 * `decodeJwtPayload` y `AuthService` de `BupasFrontend`.
 */
@Singleton
class JwtTokenDecoder @Inject constructor(
    private val json: Json
) {

    fun decodePayload(token: String): JwtTokenPayload? {
        if (token.isBlank()) return null
        val parts = token.split(".")
        if (parts.size < 2) return null

        return runCatching {
            val payloadBase64Url = parts[1]
            val padded = padBase64Url(payloadBase64Url)
            val decodedBytes = Base64.getUrlDecoder().decode(padded)
            val payloadJson = String(decodedBytes, StandardCharsets.UTF_8)
            json.decodeFromString<JwtTokenPayload>(payloadJson)
        }.getOrNull()
    }

    fun isTokenExpired(
        token: String,
        currentEpochSeconds: Long = System.currentTimeMillis() / 1_000L
    ): Boolean {
        val exp = decodePayload(token)?.exp ?: return false
        return currentEpochSeconds >= exp
    }

    fun buildUserSession(
        accessToken: String,
        refreshToken: String?,
        ssoAccessToken: String?,
        fallbackUsername: String
    ): UserSession {
        val payload = decodePayload(accessToken)
        val user = payload?.data?.user
        val targetSystem = resolveTargetSystem(payload?.data?.systems.orEmpty())

        val resolvedUsername = payload?.sub?.trim()?.takeIf { it.isNotEmpty() }
            ?: fallbackUsername.trim().uppercase()
        val resolvedFullName = listOfNotNull(
            user?.name?.trim()?.takeIf { it.isNotEmpty() },
            user?.lastname?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" ").ifBlank { resolvedUsername }

        val resolvedEmail = user?.email?.trim().orEmpty()
        val resolvedCedi = user?.branchName?.trim()?.takeIf { it.isNotEmpty() }
            ?: user?.branchCode?.trim()?.takeIf { it.isNotEmpty() }
            ?: targetSystem?.companyName?.trim()?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_CEDI_NAME

        val rawRoles = targetSystem?.roles.orEmpty()
        val resolvedRole = resolveBupasRole(rawRoles)
        val resolvedEffectiveRoles = resolveEffectiveRoles(rawRoles, resolvedRole)

        return UserSession(
            userId = user?.branchId?.ifBlank { null } ?: resolvedUsername,
            username = resolvedUsername,
            fullName = resolvedFullName,
            email = resolvedEmail,
            role = resolvedRole,
            cedi = resolvedCedi,
            accessToken = accessToken,
            refreshToken = refreshToken.orEmpty(),
            ssoAccessToken = ssoAccessToken?.takeIf { it.isNotBlank() } ?: accessToken,
            isTwoFactorVerified = true,
            effectiveRoles = resolvedEffectiveRoles
        )
    }

    private fun resolveTargetSystem(systems: List<JwtUserSystem>): JwtUserSystem? {
        if (systems.isEmpty()) return null
        return systems.firstOrNull { system ->
            BUPAS_SYSTEM_CODES.contains(system.systemCode?.trim()?.uppercase().orEmpty())
        } ?: systems.first()
    }

    private fun resolveBupasRole(roles: List<String>): BupasUserRole {
        for (rawRole in roles) {
            mapSingleRole(rawRole)?.let { return it }
        }
        return BupasUserRole.CONDUCTOR
    }

    private fun resolveEffectiveRoles(
        roles: List<String>,
        fallbackRole: BupasUserRole
    ): Set<BupasUserRole> {
        val mapped = roles.mapNotNull(::mapSingleRole).toSet()
        return mapped.ifEmpty { setOf(fallbackRole) }
    }

    private fun mapSingleRole(rawRole: String): BupasUserRole? {
        val normalized = rawRole.trim().uppercase()
        return when {
            normalized.contains("ADMIN") -> BupasUserRole.ADMINISTRADOR
            normalized.contains("GERENTE") -> BupasUserRole.GERENTE_VENTAS
            normalized.contains("COORDINADOR") || normalized.contains("LOGIST") ->
                BupasUserRole.COORDINADOR_LOGISTICO
            normalized.contains("EJECUTIVO_COMERCIAL") || normalized.contains("COMERCIAL") ->
                BupasUserRole.EJECUTIVO_COMERCIAL
            normalized.contains("CONDUCTOR") -> BupasUserRole.CONDUCTOR
            else -> null
        }
    }

    private fun padBase64Url(value: String): String {
        val remainder = value.length % 4
        return if (remainder == 0) value else value + "=".repeat(4 - remainder)
    }

    companion object {
        private const val DEFAULT_CEDI_NAME = "CEDI Coéxito"
        val BUPAS_SYSTEM_CODES = setOf(
            "CODE_BUPAS",
            "BUPAS",
            "BP",
            "CODE_CDN",
            "CN",
            "CENTRAL_NOTIFICA"
        )
    }
}

@Serializable
data class JwtTokenPayload(
    val data: JwtTokenData? = null,
    val sub: String? = null,
    val iat: Long? = null,
    val exp: Long? = null
)

@Serializable
data class JwtTokenData(
    val systems: List<JwtUserSystem>? = null,
    val user: JwtUserData? = null
)

@Serializable
data class JwtUserSystem(
    val systemId: Int? = null,
    val companyId: Int? = null,
    val systemCode: String? = null,
    val systemName: String? = null,
    val companyName: String? = null,
    val roles: List<String>? = null,
    val options: List<JwtSystemOption>? = null
)

@Serializable
data class JwtSystemOption(
    val name: String? = null,
    val accessKey: String? = null
)

@Serializable
data class JwtUserData(
    val branchCode: String? = null,
    val branchName: String? = null,
    val branchId: String? = null,
    val email: String? = null,
    val name: String? = null,
    val lastname: String? = null,
    val companyName: String? = null,
    val companyId: String? = null
)
