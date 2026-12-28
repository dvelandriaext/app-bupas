package co.com.coexito.bupas.data.local.sync

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_resource_state",
    primaryKeys = ["ownerUsername", "resourceName"],
    indices = [
        Index(value = ["ownerUsername"]),
        Index(value = ["status"])
    ]
)
data class SyncResourceStateEntity(
    val ownerUsername: String,
    val resourceName: String,
    val status: String,
    val manifestGeneratedAt: String,
    val syncGenerationId: String,
    val lastCompletedPage: Int,
    val totalPages: Int,
    val totalElements: Long,
    val syncedItems: Int,
    val lastSyncedAtEpochMs: Long,
    val errorMessage: String?
)

@Entity(
    tableName = "sync_branches",
    indices = [
        Index(value = ["code"]),
        Index(value = ["branchName"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncBranchEntity(
    @PrimaryKey val id: Long,
    val code: String,
    val branchName: String,
    val organizationCode: String,
    val regionalCode: String,
    val cityCode: String,
    val subInventory: String,
    val branchType: String,
    val status: String,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_classification_types",
    indices = [
        Index(value = ["defaultForRole"]),
        Index(value = ["code"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncClassificationTypeEntity(
    @PrimaryKey val classificationTypeId: Long,
    val code: String,
    val name: String,
    val description: String,
    val actaPrefix: String,
    val defaultForRole: Boolean,
    val allowChange: Boolean,
    val changeInfoMessage: String?,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_order_types",
    indices = [
        Index(value = ["code"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncOrderTypeEntity(
    @PrimaryKey val orderTypeOmId: Long,
    val code: String,
    val description: String,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_devolution_types",
    indices = [
        Index(value = ["code"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncDevolutionTypeEntity(
    @PrimaryKey val devolutionTypeId: Long,
    val code: String,
    val description: String,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_customers",
    indices = [
        Index(value = ["nit"]),
        Index(value = ["businessName"]),
        Index(value = ["priceListId"]),
        Index(value = ["sellerId"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncCustomerEntity(
    @PrimaryKey val clientId: Long,
    val nit: String,
    val businessName: String,
    val partySiteName: String,
    val customerLabel: String,
    val facturationAccount: String,
    val address: String,
    val city: String,
    val departament: String,
    val email: String,
    val sellerId: Long?,
    val sellerCode: String,
    val sellerName: String,
    val priceListId: Long?,
    val priceListDescription: String,
    val specialPrice: String,
    val initialCediId: Long?,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_customer_sellers",
    primaryKeys = ["customerNit", "sellerId"],
    indices = [
        Index(value = ["customerNit"]),
        Index(value = ["sellerId"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncCustomerSellerEntity(
    val customerNit: String,
    val sellerId: Long,
    val sellerCode: String,
    val sellerName: String,
    val email: String,
    val branchCode: String,
    val branchName: String,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_pickup_addresses",
    indices = [
        Index(value = ["nit"]),
        Index(value = ["customerErpId"]),
        Index(value = ["cityName"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncPickupAddressEntity(
    @PrimaryKey val addressKey: String,
    val customerErpId: Long?,
    val bupasAddressId: Long?,
    val addressSource: String,
    val nit: String,
    val businessName: String,
    val departmentId: Long?,
    val departmentName: String,
    val cityId: Long?,
    val cityName: String,
    val address: String,
    val billingAccount: String,
    val primaryEmail: String,
    val alternateEmail: String?,
    val cediId: Long?,
    val cediCode: String,
    val cediName: String,
    val customerBranchId: Long?,
    val customerBranchCode: String,
    val latitude: String?,
    val longitude: String?,
    val locationObservations: String?,
    val syncStatus: String?,
    val pendingSync: Boolean,
    val syncMessage: String?,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_price_lists",
    indices = [
        Index(value = ["specialPrice"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncPriceListEntity(
    @PrimaryKey val id: Long,
    val description: String,
    val specialPrice: String,
    val status: String,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_references",
    indices = [
        Index(value = ["referenceCode"]),
        Index(value = ["bupasGroup"]),
        Index(value = ["description"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncReferenceEntity(
    @PrimaryKey val referenceId: Long,
    val referenceCode: String,
    val description: String,
    val unitMeasure: String,
    val bupasType: String,
    val bupaModality: String,
    val bupasGroup: String,
    val initialQuantity: Long,
    val unitWeight: Double,
    val unitPurchaseValue: Double?,
    val imageUrl: String?,
    val syncGenerationId: String
)

@Entity(
    tableName = "sync_reference_price_lists",
    indices = [
        Index(value = ["priceListId", "referenceId"]),
        Index(value = ["referenceCode"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class SyncReferencePriceListEntity(
    @PrimaryKey val id: Long,
    val referenceId: Long,
    val referenceCode: String,
    val referenceDescription: String,
    val priceListId: Long,
    val priceListDescription: String,
    val price: Double,
    val previousPrice: Double?,
    val status: String,
    val syncGenerationId: String
)

/**
 * Tupla optimizada retornada por el JOIN entre [SyncReferenceEntity] y [SyncReferencePriceListEntity].
 */
data class SyncPricedReferenceTuple(
    val referenceId: Long,
    val referenceCode: String,
    val description: String,
    val unitMeasure: String,
    val bupasType: String,
    val bupaModality: String,
    val bupasGroup: String,
    val unitWeight: Double,
    val unitPurchaseValue: Double,
    val imageUrl: String?
)
