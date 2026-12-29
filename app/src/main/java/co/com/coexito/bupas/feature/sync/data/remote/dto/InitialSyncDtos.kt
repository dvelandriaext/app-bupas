package co.com.coexito.bupas.feature.sync.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Manifiesto dinámico emitido por `GET /v1/sincronizacion/inicial`.
 */
@Serializable
data class SyncManifestDto(
    val generatedAt: String = "",
    val pageSizeDefault: Int = 200,
    val pageSizeMax: Int = 1000,
    val resources: List<SyncResourceLinkDto> = emptyList()
)

@Serializable
data class SyncResourceLinkDto(
    val name: String = "",
    val href: String = ""
)

/**
 * Metadatos de paginación generados por Spring Data `PageSerializationMode.VIA_DTO`.
 * `number` es base 0; el parámetro `page` del endpoint es base 1.
 */
@Serializable
data class ViaDtoPageMetadataDto(
    val size: Int = 200,
    val number: Int = 0,
    val totalElements: Long = 0L,
    val totalPages: Int = 0
)

/**
 * Contenedor paginado `Page<T>` serializado en modo `VIA_DTO`.
 */
@Serializable
data class ViaDtoPagedResponseDto<T>(
    val content: List<T> = emptyList(),
    val page: ViaDtoPageMetadataDto = ViaDtoPageMetadataDto()
)

/** Recurso `sucursales` (`BranchResponseDTO`). */
@Serializable
data class SyncBranchDto(
    val id: Long = 0L,
    val code: String? = null,
    val branchName: String? = null,
    val organizationCode: String? = null,
    val regionalCode: String? = null,
    val cityCode: String? = null,
    val subInventory: String? = null,
    val branchType: String? = null,
    val status: String? = null
)

/** Recurso `tipos-clasificacion` (`ClassificationOptionResponseDTO`). */
@Serializable
data class SyncClassificationTypeDto(
    val classificationTypeId: Long = 0L,
    val code: String? = null,
    val name: String? = null,
    val description: String? = null,
    val actaPrefix: String? = null,
    val defaultForRole: Boolean = false,
    val allowChange: Boolean = false,
    val changeInfoMessage: String? = null
)

/** Recurso `tipos-orden` (`OrderTypeOmResponseDTO`). */
@Serializable
data class SyncOrderTypeDto(
    val orderTypeOmId: Long = 0L,
    val code: String? = null,
    val description: String? = null
)

/** Recurso `tipos-devolucion` (`DevolutionTypeResponseDTO`). */
@Serializable
data class SyncDevolutionTypeDto(
    val devolutionTypeId: Long = 0L,
    val code: String? = null,
    val description: String? = null
)

/** Vendedor asignado embebido en `clientes` (`SyncCustomerSellerDTO`). */
@Serializable
data class SyncCustomerSellerDto(
    val sellerId: Long = 0L,
    val sellerCode: String? = null,
    val sellerName: String? = null,
    val email: String? = null,
    val branchCode: String? = null,
    val branchName: String? = null
)

/** Recurso `clientes` (`SyncCustomerDTO`). */
@Serializable
data class SyncCustomerDto(
    val clientId: Long = 0L,
    val nit: String? = null,
    val businessName: String? = null,
    val partySiteName: String? = null,
    val customerLabel: String? = null,
    val facturationAccount: String? = null,
    val address: String? = null,
    val city: String? = null,
    val departament: String? = null,
    val email: String? = null,
    val sellerId: Long? = null,
    val sellerCode: String? = null,
    val sellerName: String? = null,
    val priceListId: Long? = null,
    val priceListDescription: String? = null,
    val specialPrice: String? = null,
    val initialCediId: Long? = null,
    val assignedSellers: List<SyncCustomerSellerDto> = emptyList()
)

/** Recurso `direcciones` (`PickupAddressResponseDTO`). */
@Serializable
data class SyncPickupAddressDto(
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

/** Recurso `listas-precio` (`SyncPriceListDTO`). */
@Serializable
data class SyncPriceListDto(
    val id: Long = 0L,
    val description: String? = null,
    val specialPrice: String? = null,
    val status: String? = null
)

/** Recurso `referencias` (`PickupOrderArticleItemResponseDTO`). */
@Serializable
data class SyncReferenceDto(
    val referenceId: Long = 0L,
    val referenceCode: String? = null,
    val description: String? = null,
    val unitMeasure: String? = null,
    val bupasType: String? = null,
    val bupaModality: String? = null,
    val bupasGroup: String? = null,
    val initialQuantity: Long = 0L,
    val unitWeight: Double? = null,
    val unitPurchaseValue: Double? = null,
    val imageUrl: String? = null
)

/** Recurso `referencias-listas` (`SyncReferencePriceListDTO`). */
@Serializable
data class SyncReferencePriceListDto(
    val id: Long = 0L,
    val referenceId: Long = 0L,
    val referenceCode: String? = null,
    val referenceDescription: String? = null,
    val priceListId: Long = 0L,
    val priceListDescription: String? = null,
    val price: Double? = null,
    val previousPrice: Double? = null,
    val status: String? = null
)
