package co.com.coexito.bupas.data.remote.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive

/**
 * Serializador flexible que acepta identificadores numéricos o textuales desde JSON
 * (ej. `19594` en `BupasBackend` o `"SOL-2026-00148"` en pruebas).
 */
object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder
        if (jsonDecoder != null) {
            val element = jsonDecoder.decodeJsonElement()
            if (element is JsonPrimitive) {
                return element.content
            }
        }
        return decoder.decodeString()
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

/**
 * Contenedor paginado estándar `PagedResponseDTO<T>` retornado por `BupasBackend`
 * luego de desempaquetar el envelope `Result<T>`.
 */
@Serializable
data class BackendPagedResponseDto<T>(
    val content: List<T> = emptyList(),
    val page: Int = 0,
    val size: Int = 5,
    val totalElements: Long = 0L,
    val totalPages: Int = 0,
    val first: Boolean = true,
    val last: Boolean = true
)

/**
 * Contrato espejo de `OrderDetailResponseDTO` en `BupasBackend` para
 * `GET /v1/ordenes-recoleccion/asignadas` y `GET /v1/ordenes-recoleccion/{idSolicitud}`.
 */
@Serializable
data class BackendOrderDetailDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val solicitudId: String = "",
    val recollectionOm: String? = null,
    val orderDate: String? = null,
    val requestDate: String? = null,
    val orderStatusCode: String? = null,
    val orderStatusDescription: String? = null,
    val globalStatus: String? = null,
    val commercialStatus: String? = null,
    val processStatus: String? = null,
    val devolutionTypeId: Long? = null,
    val devolutionTypeCode: String? = null,
    val devolutionTypeDescription: String? = null,
    val classificationTypeId: Long? = null,
    val classification: String? = null,
    val observations: String? = null,
    val primaryEmail: String? = null,
    val alternateEmail: String? = null,
    val totalRequestedQuantity: Long? = null,
    val totalRequestedWeightKg: Double? = null,
    val totalOrderValue: Double? = null,
    val branch: BackendBranchInfoDto? = null,
    val seller: BackendSellerInfoDto? = null,
    val customer: BackendCustomerInfoDto? = null,
    val pickupAddress: BackendPickupAddressInfoDto? = null,
    val planning: BackendPlanningInfoDto? = null,
    val fieldCollection: BackendFieldCollectionInfoDto? = null,
    val items: List<BackendOrderLineInfoDto> = emptyList(),
    val provenients: List<BackendOrderProvenientDto> = emptyList(),
    val acta: BackendOrderActaSummaryDto? = null
)

@Serializable
data class BackendBranchInfoDto(
    val branchId: Long? = null,
    val code: String? = null,
    val name: String? = null
)

@Serializable
data class BackendSellerInfoDto(
    val sellerId: Long? = null,
    val code: String? = null,
    val fullName: String? = null,
    val email: String? = null
)

@Serializable
data class BackendCustomerInfoDto(
    val customerErpId: Long? = null,
    val nit: String? = null,
    val businessName: String? = null,
    val billingAccount: String? = null,
    val email: String? = null,
    val phone: String? = null
)

@Serializable
data class BackendPickupAddressInfoDto(
    val bupasAddressId: Long? = null,
    val address: String? = null,
    val department: String? = null,
    val city: String? = null,
    val latitude: String? = null,
    val longitude: String? = null,
    val locationObservations: String? = null
)

@Serializable
data class BackendPlanningInfoDto(
    val planningId: Long? = null,
    val otmPlanningId: String? = null,
    val scheduledPickupDate: String? = null,
    val driverDocument: String? = null,
    val driverName: String? = null,
    val vehiclePlate: String? = null,
    val plannerUser: String? = null,
    val planningStatus: String? = null
)

@Serializable
data class BackendFieldCollectionInfoDto(
    val fieldCollectionId: Long? = null,
    val status: String? = null,
    val assignedAt: String? = null,
    val attentionStartedAt: String? = null,
    val finishedAt: String? = null,
    val driverDocument: String? = null,
    val driverName: String? = null,
    val vehiclePlate: String? = null,
    val noveltyDetail: String? = null,
    val adjustmentObservation: String? = null,
    val appliesProvenients: Boolean = false,
    val deliveryResponsibleName: String? = null,
    val deliveryResponsibleDocument: String? = null,
    val closingObservations: String? = null,
    val driverSignatureUrl: String? = null,
    val photoEvidenceUrl: String? = null,
    val totalActaUnits: Long? = null,
    val totalActaWeightKg: Double? = null,
    val totalActaValue: Double? = null
)

@Serializable
data class BackendOrderLineInfoDto(
    val detailId: Long? = null,
    val referenceId: Long? = null,
    val referenceCode: String? = null,
    val referenceDescription: String? = null,
    val batteryGroup: String? = null,
    val unitMeasure: String? = null,
    val requestedQuantity: Long? = null,
    val actaQuantity: Long? = null,
    val receivedQuantity: Long? = null,
    val unitWeightKg: Double? = null,
    val requestedTotalWeightKg: Double? = null,
    val actaTotalWeightKg: Double? = null,
    val purchaseUnitValue: Double? = null,
    val actaTotalValue: Double? = null
)

@Serializable
data class BackendOrderProvenientDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val provenientId: String = "",
    val nit: String? = null,
    val businessName: String? = null,
    val batteryType: String? = null,
    val batteryQuantity: Long? = null,
    val phone: String? = null,
    val email: String? = null,
    val department: String? = null,
    val municipality: String? = null,
    val address: String? = null
)

@Serializable
data class BackendOrderActaSummaryDto(
    val actaId: Long? = null,
    val actaNumber: String? = null,
    val classification: String? = null,
    val actaStatus: String? = null,
    val deliveryStatus: String? = null,
    val generatedAt: String? = null,
    val sentAt: String? = null,
    val fileName: String? = null,
    val destinationEmails: String? = null,
    val errorDetail: String? = null
)
