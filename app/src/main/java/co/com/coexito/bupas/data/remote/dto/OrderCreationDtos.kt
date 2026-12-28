package co.com.coexito.bupas.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Respuesta de `GET /v1/autenticacion/sesion` (`ValidateSessionResponseDTO`).
 */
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

/**
 * Respuesta de `GET /v1/sucursales/cedis` (`BranchResponseDTO`).
 */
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

/**
 * Respuesta de `GET /v1/clientes` (`CustomerSummaryResponseDTO`).
 */
@Serializable
data class CustomerSummaryDto(
    val clientId: Long? = null,
    val nit: String? = null,
    val businessName: String? = null,
    val partySiteName: String? = null,
    val customerLabel: String? = null,
    val facturationAccount: String? = null,
    val address: String? = null,
    val city: String? = null,
    val departament: String? = null,
    val email: String? = null
)

/**
 * Opción de clasificación BUPAS (`ClassificationOptionResponseDTO`).
 */
@Serializable
data class ClassificationOptionDto(
    val classificationTypeId: Long? = null,
    val code: String? = null,
    val name: String? = null,
    val description: String? = null,
    val actaPrefix: String? = null,
    val defaultForRole: Boolean = false,
    val allowChange: Boolean = true,
    val changeInfoMessage: String? = null
)

/**
 * Respuesta de `GET /v1/clientes/{nit}` (`CustomerDetailResponseDTO`).
 */
@Serializable
data class CustomerDetailDto(
    val customerErpId: Long? = null,
    val nit: String? = null,
    val businessName: String? = null,
    val customerLabel: String? = null,
    val primaryBillingAccount: String? = null,
    val primaryEmail: String? = null,
    val defaultClassification: String? = null,
    val defaultClassificationDescription: String? = null,
    val allowClassificationChange: Boolean = true,
    val classificationOptions: List<ClassificationOptionDto>? = null,
    val priceListId: Long? = null,
    val priceListDescription: String? = null,
    val sellerId: Long? = null,
    val sellerCode: String? = null,
    val sellerName: String? = null,
    val initialCediId: Long? = null,
    val initialCediCode: String? = null,
    val initialCediName: String? = null
)

/**
 * Respuesta de `GET /v1/clientes/{nit}/direcciones` (`PickupAddressResponseDTO`).
 */
@Serializable
data class PickupAddressDto(
    val customerErpId: Long? = null,
    val bupasAddressId: Long? = null,
    val addressSource: String? = null,
    val nit: String? = null,
    val businessName: String? = null,
    val departmentId: Long? = null,
    val departmentName: String? = null,
    val cityId: Long? = null,
    val cityName: String? = null,
    val address: String? = null,
    val billingAccount: String? = null,
    val primaryEmail: String? = null,
    val alternateEmail: String? = null,
    val cediId: Long? = null,
    val cediCode: String? = null,
    val cediName: String? = null,
    val customerBranchId: Long? = null,
    val customerBranchCode: String? = null,
    val latitude: String? = null,
    val longitude: String? = null,
    val locationObservations: String? = null,
    val syncStatus: String? = null,
    val pendingSync: Boolean = false,
    val syncMessage: String? = null
)

/**
 * Respuesta de `GET /v1/ordenes-recoleccion/tipos-orden-om` (`OrderTypeOmResponseDTO`).
 */
@Serializable
data class OrderTypeOmDto(
    val orderTypeOmId: Long? = null,
    val code: String? = null,
    val description: String? = null
)

/**
 * Respuesta de `GET /v1/ordenes-recoleccion/tipos-devolucion` (`DevolutionTypeResponseDTO`).
 */
@Serializable
data class DevolutionTypeDto(
    val devolutionTypeId: Long? = null,
    val code: String? = null,
    val description: String? = null
)

/**
 * Artículo BUPAS (`04_*`) en la lista de precios del cliente (`PickupOrderArticleItemResponseDTO`).
 */
@Serializable
data class PickupOrderArticleItemDto(
    val referenceId: Long? = null,
    val referenceCode: String? = null,
    val description: String? = null,
    val unitMeasure: String? = null,
    val bupasType: String? = null,
    val bupaModality: String? = null,
    val bupasGroup: String? = null,
    val initialQuantity: Long? = null,
    val unitWeight: Double? = null,
    val unitPurchaseValue: Double? = null,
    val imageUrl: String? = null
)

/**
 * Respuesta de `GET /v1/ordenes-recoleccion/clientes/{nit}/articulos` (`PickupOrderLinesConfigResponseDTO`).
 */
@Serializable
data class PickupOrderLinesConfigDto(
    val nit: String? = null,
    val businessName: String? = null,
    val priceListId: Long? = null,
    val priceListDescription: String? = null,
    val devolutionTypes: List<DevolutionTypeDto>? = null,
    val defaultDevolutionType: DevolutionTypeDto? = null,
    val devolutionTypeReadOnly: Boolean = true,
    val articles: List<PickupOrderArticleItemDto>? = null
)

@Serializable
data class CreatePickupOrderLineRequestDto(
    val referenceId: Long,
    val quantity: Long
)

/**
 * Cuerpo de `POST /v1/ordenes-recoleccion` (`CreatePickupOrderRequestDTO`).
 */
@Serializable
data class CreatePickupOrderRequestDto(
    val nit: String,
    val classificationTypeId: Long,
    val customerErpAddressId: Long? = null,
    val bupasAddressId: Long? = null,
    val branchId: Long,
    val sellerId: Long,
    val orderTypeOmId: Long,
    val billingAccount: String? = null,
    val alternateEmail: String? = null,
    val devolutionTypeId: Long,
    val nationalCollection: Boolean? = null,
    val nationalBranchId: Long? = null,
    val observations: String? = null,
    val originOrderId: Long? = null,
    val percentageWithoutIncome: Long = 100L,
    val businessUnit: String = "COEXITO U.N.",
    val requestType: String = "Recolección BUPAS",
    val lines: List<CreatePickupOrderLineRequestDto>
)

/**
 * Respuesta de `POST /v1/ordenes-recoleccion` (`CreatePickupOrderResponseDTO`).
 */
@Serializable
data class CreatePickupOrderResponseDto(
    val orderId: Long? = null,
    val sourceOrder: String? = null,
    val recollectionOm: String? = null,
    val orderStatusCode: String? = null,
    val orderStatusDescription: String? = null,
    val processStatus: String? = null,
    val integrationOutcome: String? = null,
    val totalQuantity: Long? = null,
    val totalWeight: Double? = null,
    val totalAmount: Double? = null,
    val attemptsExecuted: Int? = null,
    val errorCode: String? = null,
    val errorDescription: String? = null,
    val idDms: String? = null,
    val message: String? = null
)
