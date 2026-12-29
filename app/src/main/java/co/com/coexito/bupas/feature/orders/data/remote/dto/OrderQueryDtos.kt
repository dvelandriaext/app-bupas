package co.com.coexito.bupas.feature.orders.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Respuesta de `GET /v1/territorios` (`TerritoryResponseDTO`).
 */
@Serializable
data class TerritoryResponseDto(
    val territoryId: Long = 0L,
    val territoryName: String? = null,
    val territoryNumber: String? = null
)

/**
 * Respuesta de `GET /v1/procesos-orden/RECO/estados` (`OrderStatusResponseDTO`).
 */
@Serializable
data class OrderStatusCatalogDto(
    val id: Long = 0L,
    val code: String? = null,
    val description: String? = null,
    val globalStatus: String? = null,
    val commercialStatus: String? = null,
    val status: String? = null
)

/**
 * Respuesta de `GET /v1/vendedores` (`SellerResponseDTO`).
 */
@Serializable
data class SellerInfoDto(
    val sellerId: Long = 0L,
    val sellerDocumentNumber: String? = null,
    val sellerCode: String? = null,
    val sellerName: String? = null,
    val sellerLastName: String? = null,
    val sellerBranchCode: String? = null,
    val sellerBranchName: String? = null,
    val sellerCediId: Long? = null,
    val sellerCediCode: String? = null,
    val sellerCediName: String? = null,
    val organizationCode: String? = null
)

/**
 * Respuesta de `GET /v1/ordenes-recoleccion` (`OrderSummaryResponseDTO`).
 */
@Serializable
data class BackendOrderSummaryDto(
    val solicitudId: Long = 0L,
    val recollectionOm: String? = null,
    val otmPlanningId: String? = null,
    val orderDate: String? = null,
    val scheduledPickupDate: String? = null,
    val orderStatusCode: String? = null,
    val orderStatusDescription: String? = null,
    val globalStatus: String? = null,
    val commercialStatus: String? = null,
    val processStatus: String? = null,
    val fieldCollectionStatus: String? = null,
    val classification: String? = null,
    val branchId: Long? = null,
    val branchCode: String? = null,
    val branchName: String? = null,
    val customerNit: String? = null,
    val customerName: String? = null,
    val pickupAddress: String? = null,
    val department: String? = null,
    val city: String? = null,
    val locationObservations: String? = null,
    val sellerId: Long? = null,
    val sellerCode: String? = null,
    val sellerName: String? = null,
    val driverDocument: String? = null,
    val driverName: String? = null,
    val vehiclePlate: String? = null,
    val totalRequestedQuantity: Long? = null,
    val totalActaQuantity: Long? = null,
    val totalRequestedWeightKg: Double? = null,
    val totalActaWeightKg: Double? = null,
    val totalOrderValue: Double? = null,
    val totalActaValue: Double? = null,
    val actaNumber: String? = null,
    val billingAccount: String? = null,
    val devolutionTypeId: Long? = null,
    val devolutionTypeCode: String? = null,
    val devolutionTypeDescription: String? = null,
    val createdBy: String? = null,
    val territoryName: String? = null,
    val omAttemptsCount: Int? = null,
    val maxOmAttempts: Int? = null,
    val integrationError: Boolean = false,
    val relaunchable: Boolean = false
)
