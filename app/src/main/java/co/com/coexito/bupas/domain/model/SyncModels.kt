package co.com.coexito.bupas.domain.model

import androidx.compose.runtime.Immutable

enum class SyncResourceStatus {
    IDLE,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}

enum class SyncTriggerMode {
    POST_LOGIN,
    MANUAL_REFRESH,
    RESUME_INCOMPLETE
}

@Immutable
data class ResourceSyncProgress(
    val resourceName: String,
    val status: SyncResourceStatus = SyncResourceStatus.IDLE,
    val syncedItems: Int = 0,
    val totalItems: Long = 0L,
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val lastSyncedAtEpochMs: Long = 0L,
    val errorMessage: String? = null
)

@Immutable
data class InitialSyncState(
    val isRunning: Boolean = false,
    val overallProgress: Float = 0f,
    val currentResourceName: String? = null,
    val manifestGeneratedAt: String? = null,
    val lastCompletedAtEpochMs: Long? = null,
    val resources: List<ResourceSyncProgress> = emptyList(),
    val errorMessage: String? = null
) {
    val isReadyOffline: Boolean
        get() = resources.isNotEmpty() && resources.all { it.status == SyncResourceStatus.COMPLETED }

    val hasPartialErrors: Boolean
        get() = resources.any { it.status == SyncResourceStatus.FAILED }
}

@Immutable
data class SyncBranch(
    val id: Long,
    val code: String,
    val branchName: String,
    val branchType: String
)

@Immutable
data class SyncClassificationOption(
    val classificationTypeId: Long,
    val code: String,
    val name: String,
    val actaPrefix: String,
    val defaultForRole: Boolean,
    val allowChange: Boolean
)

@Immutable
data class SyncOrderType(
    val orderTypeOmId: Long,
    val code: String,
    val description: String
)

@Immutable
data class SyncDevolutionType(
    val devolutionTypeId: Long,
    val code: String,
    val description: String
)

@Immutable
data class SyncCustomerSeller(
    val sellerId: Long,
    val sellerCode: String,
    val sellerName: String,
    val email: String,
    val branchCode: String,
    val branchName: String
)

@Immutable
data class SyncCustomer(
    val clientId: Long,
    val nit: String,
    val businessName: String,
    val partySiteName: String,
    val customerLabel: String,
    val address: String,
    val city: String,
    val departament: String,
    val email: String,
    val priceListId: Long?,
    val priceListDescription: String,
    val specialPrice: String,
    val initialCediId: Long?,
    val assignedSellers: List<SyncCustomerSeller> = emptyList()
)

@Immutable
data class SyncPickupAddress(
    val addressKey: String,
    val customerErpId: Long?,
    val bupasAddressId: Long?,
    val addressSource: String,
    val nit: String,
    val businessName: String,
    val departmentName: String,
    val cityName: String,
    val address: String,
    val primaryEmail: String,
    val cediCode: String,
    val cediName: String
)

@Immutable
data class SyncPricedArticle(
    val referenceId: Long,
    val referenceCode: String,
    val description: String,
    val unitMeasure: String,
    val bupasGroup: String,
    val unitWeightKg: Double,
    val unitPurchaseValue: Double,
    val imageUrl: String?
)

@Immutable
data class OfflineOrderCreationCatalogs(
    val branches: List<SyncBranch> = emptyList(),
    val classificationTypes: List<SyncClassificationOption> = emptyList(),
    val orderTypes: List<SyncOrderType> = emptyList(),
    val devolutionTypes: List<SyncDevolutionType> = emptyList(),
    val customers: List<SyncCustomer> = emptyList()
)
