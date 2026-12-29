package co.com.coexito.bupas.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ValidateSessionResponseDto(
    val valid: Boolean = false,
    val authProvider: String? = null,
    val mfaVerified: Boolean = false,
    val user: SessionUserContextDto? = null,
    val validatedAt: String? = null
)

@Serializable
data class SessionUserContextDto(
    val username: String? = null,
    val email: String? = null,
    val fullName: String? = null,
    val sellerId: Long? = null,
    val sellerCode: String? = null,
    val branchCode: List<String>? = null,
    val roles: List<String>? = null,
    val permissions: List<String>? = null
)

@Serializable
data class BranchResponseDto(
    val id: Long? = null,
    val code: String? = null,
    val branchName: String? = null,
    val organizationCode: String? = null,
    val regionalCode: String? = null,
    val cityCode: String? = null,
    val subInventory: String? = null,
    val branchType: String? = null,
    val status: String? = null
)
