package co.com.coexito.bupas.domain.model

import androidx.compose.runtime.Immutable

@Immutable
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

@Immutable
data class CediBranch(
    val id: Long,
    val code: String,
    val branchName: String,
    val cityCode: String,
    val branchType: String
)

@Immutable
data class CustomerSearchItem(
    val clientId: Long,
    val nit: String,
    val businessName: String,
    val partySiteName: String,
    val customerLabel: String,
    val billingAccount: String,
    val address: String,
    val city: String,
    val department: String,
    val email: String
)

@Immutable
data class ClassificationOptionItem(
    val classificationTypeId: Long,
    val code: String,
    val name: String,
    val description: String,
    val actaPrefix: String,
    val defaultForRole: Boolean,
    val allowChange: Boolean,
    val changeInfoMessage: String?
)

@Immutable
data class CustomerCommercialDetail(
    val customerErpId: Long?,
    val nit: String,
    val businessName: String,
    val customerLabel: String,
    val primaryBillingAccount: String,
    val primaryEmail: String,
    val defaultClassification: String,
    val defaultClassificationDescription: String,
    val allowClassificationChange: Boolean,
    val classificationOptions: List<ClassificationOptionItem>,
    val priceListId: Long?,
    val priceListDescription: String,
    val sellerId: Long?,
    val sellerCode: String,
    val sellerName: String,
    val initialCediId: Long?,
    val initialCediCode: String,
    val initialCediName: String
)

@Immutable
data class CustomerPickupAddressItem(
    val addressKey: String,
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
    val alternateEmail: String,
    val cediId: Long?,
    val cediCode: String,
    val cediName: String,
    val latitude: String,
    val longitude: String,
    val locationObservations: String,
    val syncStatus: String,
    val pendingSync: Boolean
) {
    val isOracleSource: Boolean
        get() = addressSource.equals("ORACLE", ignoreCase = true)

    val isGeolocated: Boolean
        get() = latitude.isNotBlank() && longitude.isNotBlank()
}

@Immutable
data class OrderTypeOmItem(
    val orderTypeOmId: Long,
    val code: String,
    val description: String
)

@Immutable
data class DevolutionTypeItem(
    val devolutionTypeId: Long,
    val code: String,
    val description: String
)

@Immutable
data class CustomerArticleItem(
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
data class OrderLinesConfig(
    val nit: String,
    val businessName: String,
    val priceListId: Long?,
    val priceListDescription: String,
    val devolutionTypes: List<DevolutionTypeItem>,
    val defaultDevolutionType: DevolutionTypeItem?,
    val devolutionTypeReadOnly: Boolean,
    val articles: List<CustomerArticleItem>
)

@Immutable
data class CreatePickupOrderLineCommand(
    val referenceId: Long,
    val quantity: Long
)

@Immutable
data class CreatePickupOrderCommand(
    val nit: String,
    val classificationTypeId: Long,
    val customerErpAddressId: Long?,
    val bupasAddressId: Long?,
    val branchId: Long,
    val sellerId: Long,
    val orderTypeOmId: Long,
    val billingAccount: String?,
    val alternateEmail: String?,
    val devolutionTypeId: Long,
    val observations: String?,
    val lines: List<CreatePickupOrderLineCommand>
)

@Immutable
data class CreatedPickupOrderResult(
    val orderId: Long,
    val sourceOrder: String,
    val recollectionOm: String?,
    val orderStatusCode: String,
    val orderStatusDescription: String,
    val processStatus: String,
    val integrationOutcome: String,
    val totalQuantity: Long,
    val totalWeightKg: Double,
    val totalAmount: Double,
    val errorCode: String?,
    val errorDescription: String?,
    val message: String
)

enum class OrderValidationIssueCode {
    CLASSIFICATION_MISSING,
    ADDRESS_MISSING,
    ADDRESS_SYNC_ERROR,
    EMAIL_INVALID,
    DEVOLUTION_TYPE_MISSING,
    ORDER_TYPE_OM_MISSING,
    ZERO_QUANTITY,
    DUPLICATE_REFERENCES
}

@Immutable
data class OrderValidationIssue(
    val code: OrderValidationIssueCode,
    val title: String,
    val description: String
)

@Immutable
data class PickupOrderClientValidationResult(
    val isValid: Boolean,
    val issues: List<OrderValidationIssue>,
    val emailErrorMessage: String? = null
) {
    val hasMissingClassification: Boolean
        get() = issues.any { it.code == OrderValidationIssueCode.CLASSIFICATION_MISSING }

    val hasMissingDevolutionType: Boolean
        get() = issues.any { it.code == OrderValidationIssueCode.DEVOLUTION_TYPE_MISSING }
}

enum class QueuedOrderStatus {
    PENDING,
    ERROR,
    SENT
}

@Immutable
data class QueuedPickupOrder(
    val idempotencyKey: String,
    val customerNit: String,
    val customerName: String,
    val addressSummary: String,
    val cediName: String,
    val sellerDisplay: String,
    val classificationCode: String,
    val devolutionDescription: String,
    val orderTypeOmDescription: String,
    val totalUnits: Int,
    val estimatedWeightKg: Double,
    val estimatedValue: Double,
    val command: CreatePickupOrderCommand,
    val status: QueuedOrderStatus,
    val retryCount: Int,
    val lastErrorMessage: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val createdOrderId: Long? = null,
    val createdSourceOrder: String? = null
)

class TransientOrderSubmissionException(
    message: String,
    val httpCode: Int? = null,
    cause: Throwable? = null
) : RuntimeException(message, cause)
