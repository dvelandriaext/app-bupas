package co.com.coexito.bupas.domain.shared


data class OrderCreationSessionContext(
    val username: String,
    val fullName: String,
    val email: String,
    val sellerId: Long?,
    val sellerCode: String?,
    val branchCodes: List<String>,
    val roles: List<String>
) {
    val isJuniorCommercial: Boolean
        get() = roles.any { it.contains("JUNIOR", ignoreCase = true) }
}

data class CediBranch(
    val id: Long,
    val code: String,
    val branchName: String,
    val cityCode: String,
    val branchType: String
)
