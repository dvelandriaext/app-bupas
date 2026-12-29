package co.com.coexito.bupas.domain.shared


data class SyncBranch(
    val id: Long,
    val code: String,
    val branchName: String,
    val branchType: String
)

data class SyncClassificationOption(
    val classificationTypeId: Long,
    val code: String,
    val name: String,
    val actaPrefix: String,
    val defaultForRole: Boolean,
    val allowChange: Boolean
)

data class SyncOrderType(
    val orderTypeOmId: Long,
    val code: String,
    val description: String
)

data class SyncDevolutionType(
    val devolutionTypeId: Long,
    val code: String,
    val description: String
)

data class SyncCustomerSeller(
    val sellerId: Long,
    val sellerCode: String,
    val sellerName: String,
    val email: String,
    val branchCode: String,
    val branchName: String
)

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

data class OfflineOrderCreationCatalogs(
    val branches: List<SyncBranch> = emptyList(),
    val classificationTypes: List<SyncClassificationOption> = emptyList(),
    val orderTypes: List<SyncOrderType> = emptyList(),
    val devolutionTypes: List<SyncDevolutionType> = emptyList(),
    val customers: List<SyncCustomer> = emptyList()
)
