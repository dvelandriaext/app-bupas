package co.com.coexito.bupas.data.remote.mapper

import co.com.coexito.bupas.data.remote.dto.ArticuloBupasDto
import co.com.coexito.bupas.data.remote.dto.BackendBranchInfoDto
import co.com.coexito.bupas.data.remote.dto.BackendCustomerInfoDto
import co.com.coexito.bupas.data.remote.dto.BackendFieldCollectionInfoDto
import co.com.coexito.bupas.data.remote.dto.BackendOrderActaSummaryDto
import co.com.coexito.bupas.data.remote.dto.BackendOrderDetailDto
import co.com.coexito.bupas.data.remote.dto.BackendOrderLineInfoDto
import co.com.coexito.bupas.data.remote.dto.BackendOrderProvenientDto
import co.com.coexito.bupas.data.remote.dto.BackendPickupAddressInfoDto
import co.com.coexito.bupas.data.remote.dto.BackendPlanningInfoDto
import co.com.coexito.bupas.data.remote.dto.BackendSellerInfoDto
import co.com.coexito.bupas.data.remote.dto.OrderDto
import co.com.coexito.bupas.data.remote.dto.TerceroProvenienteDto
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.domain.shared.OrdenStatus

private val ISO_DATE_PREFIX_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}.*")

/**
 * Convierte el DTO estándar de `BupasBackend` (`OrderDetailResponseDTO`) al DTO local [OrderDto]
 * utilizado por la caché Room y los mappers de dominio.
 */
fun BackendOrderDetailDto.toOrderDto(): OrderDto {
    val resolvedStatus = fieldCollection?.status?.trim()?.takeIf { it.isNotEmpty() }
        ?: OrdenStatus.ORDEN_ASIGNADA.name
    val resolvedObservations = observations?.trim()?.takeIf { it.isNotEmpty() }
        ?: pickupAddress?.locationObservations?.trim().orEmpty()

    return OrderDto(
        numeroSolicitud = solicitudId.trim(),
        identificadorOm = recollectionOm?.trim()?.takeIf { it.isNotEmpty() } ?: "-",
        cedi = formatBranchLabel(branch),
        fechaRecoleccion = extractIsoDate(
            planning?.scheduledPickupDate ?: orderDate ?: requestDate
        ),
        nitCliente = customer?.nit?.trim().orEmpty(),
        razonSocialCliente = customer?.businessName?.trim().orEmpty(),
        direccionRecogida = pickupAddress?.address?.trim().orEmpty(),
        departamento = pickupAddress?.department?.trim().orEmpty(),
        ciudad = pickupAddress?.city?.trim().orEmpty(),
        vendedor = seller?.fullName?.trim()?.takeIf { it.isNotEmpty() }
            ?: seller?.code?.trim().orEmpty(),
        tipoDevolucion = formatDevolutionType(
            code = devolutionTypeCode,
            description = devolutionTypeDescription,
            fallbackClassification = classification
        ),
        observacionesIniciales = resolvedObservations,
        estado = resolvedStatus,
        articulos = items.map { it.toArticuloDto() },
        aplicaProvenientes = fieldCollection?.appliesProvenients ?: provenients.isNotEmpty(),
        provenientes = provenients.map { it.toProvenienteDto() },
        numeroActaGenerada = acta?.actaNumber?.trim()?.takeIf { it.isNotEmpty() },
        detalleNovedad = fieldCollection?.noveltyDetail?.trim()?.takeIf { it.isNotEmpty() },
        observacionesCampo = fieldCollection?.closingObservations?.trim()?.takeIf { it.isNotEmpty() }
            ?: fieldCollection?.adjustmentObservation?.trim().orEmpty(),
        nombreResponsableEntrega = fieldCollection?.deliveryResponsibleName?.trim().orEmpty(),
        identificacionResponsableEntrega = fieldCollection?.deliveryResponsibleDocument?.trim().orEmpty(),
        fechaHoraInicioAtencion = fieldCollection?.attentionStartedAt,
        fechaHoraFinalizacion = fieldCollection?.finishedAt,
        firmaDigitalBase64 = fieldCollection?.driverSignatureUrl,
        telefonoCliente = customer?.phone?.trim().orEmpty(),
        correoPrincipalCliente = primaryEmail?.trim()?.takeIf { it.isNotEmpty() }
            ?: customer?.email?.trim().orEmpty(),
        correoAlternoCliente = alternateEmail?.trim()?.takeIf { it.isNotEmpty() },
        conductorNombre = fieldCollection?.driverName?.trim()?.takeIf { it.isNotEmpty() }
            ?: planning?.driverName?.trim().orEmpty(),
        conductorCedula = fieldCollection?.driverDocument?.trim()?.takeIf { it.isNotEmpty() }
            ?: planning?.driverDocument?.trim().orEmpty(),
        placaVehiculo = fieldCollection?.vehiclePlate?.trim()?.takeIf { it.isNotEmpty() }
            ?: planning?.vehiclePlate?.trim().orEmpty(),
        estadoGeneracionActa = acta?.actaStatus,
        estadoEnvioActa = acta?.deliveryStatus,
        detalleErrorActa = acta?.errorDetail
    )
}

fun BackendOrderDetailDto.toDomain(isPendingSync: Boolean = false): OrdenRecoleccion =
    toOrderDto().toDomain(isPendingSync = isPendingSync)

/**
 * Convierte [OrderDto] al contrato [BackendOrderDetailDto] para simulaciones en [FakeOrderApiService].
 */
fun OrderDto.toBackendDetailDto(): BackendOrderDetailDto {
    val devParts = tipoDevolucion.split("-", limit = 2)
    val devCode = devParts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }
    val devDesc = devParts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }

    return BackendOrderDetailDto(
        solicitudId = numeroSolicitud,
        recollectionOm = identificadorOm.takeIf { it != "-" },
        orderDate = fechaRecoleccion,
        devolutionTypeCode = devCode,
        devolutionTypeDescription = devDesc,
        observations = observacionesIniciales,
        primaryEmail = correoPrincipalCliente,
        alternateEmail = correoAlternoCliente,
        branch = BackendBranchInfoDto(name = cedi),
        seller = BackendSellerInfoDto(fullName = vendedor),
        customer = BackendCustomerInfoDto(
            nit = nitCliente,
            businessName = razonSocialCliente,
            email = correoPrincipalCliente,
            phone = telefonoCliente
        ),
        pickupAddress = BackendPickupAddressInfoDto(
            address = direccionRecogida,
            department = departamento,
            city = ciudad
        ),
        planning = BackendPlanningInfoDto(
            scheduledPickupDate = fechaRecoleccion,
            driverDocument = conductorCedula,
            driverName = conductorNombre,
            vehiclePlate = placaVehiculo
        ),
        fieldCollection = BackendFieldCollectionInfoDto(
            status = estado,
            attentionStartedAt = fechaHoraInicioAtencion,
            finishedAt = fechaHoraFinalizacion,
            driverDocument = conductorCedula,
            driverName = conductorNombre,
            vehiclePlate = placaVehiculo,
            noveltyDetail = detalleNovedad,
            appliesProvenients = aplicaProvenientes,
            deliveryResponsibleName = nombreResponsableEntrega,
            deliveryResponsibleDocument = identificacionResponsableEntrega,
            closingObservations = observacionesCampo,
            driverSignatureUrl = firmaDigitalBase64
        ),
        items = articulos.map { it.toBackendLineDto() },
        provenients = provenientes.map { it.toBackendProvenientDto() },
        acta = if (numeroActaGenerada != null || estadoGeneracionActa != null || estadoEnvioActa != null) {
            BackendOrderActaSummaryDto(
                actaNumber = numeroActaGenerada,
                actaStatus = estadoGeneracionActa,
                deliveryStatus = estadoEnvioActa,
                errorDetail = detalleErrorActa
            )
        } else {
            null
        }
    )
}

private fun BackendOrderLineInfoDto.toArticuloDto(): ArticuloBupasDto = ArticuloBupasDto(
    codigoArticulo = referenceCode?.trim().orEmpty(),
    descripcion = referenceDescription?.trim().orEmpty(),
    cantidadInicial = (requestedQuantity ?: 0L).toInt(),
    cantidadActa = actaQuantity?.toInt(),
    pesoUnitarioKg = unitWeightKg ?: 0.0,
    valorCompraUnitario = purchaseUnitValue ?: 0.0
)

private fun ArticuloBupasDto.toBackendLineDto(): BackendOrderLineInfoDto = BackendOrderLineInfoDto(
    referenceCode = codigoArticulo,
    referenceDescription = descripcion,
    requestedQuantity = cantidadInicial.toLong(),
    actaQuantity = cantidadActa?.toLong(),
    unitWeightKg = pesoUnitarioKg,
    purchaseUnitValue = valorCompraUnitario
)

private fun BackendOrderProvenientDto.toProvenienteDto(): TerceroProvenienteDto = TerceroProvenienteDto(
    id = provenientId,
    nit = nit?.trim().orEmpty(),
    razonSocial = businessName?.trim().orEmpty(),
    tipoBateria = batteryType?.trim().orEmpty(),
    cantidadBaterias = (batteryQuantity ?: 0L).toInt(),
    telefono = phone?.trim().orEmpty(),
    correoElectronico = email?.trim().orEmpty()
)

private fun TerceroProvenienteDto.toBackendProvenientDto(): BackendOrderProvenientDto =
    BackendOrderProvenientDto(
        provenientId = id,
        nit = nit,
        businessName = razonSocial,
        batteryType = tipoBateria,
        batteryQuantity = cantidadBaterias.toLong(),
        phone = telefono,
        email = correoElectronico
    )

private fun formatBranchLabel(branch: BackendBranchInfoDto?): String {
    if (branch == null) return "-"
    return listOfNotNull(
        branch.code?.trim()?.takeIf { it.isNotEmpty() },
        branch.name?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(" - ").ifBlank { "-" }
}

private fun formatDevolutionType(
    code: String?,
    description: String?,
    fallbackClassification: String?
): String {
    val combined = listOfNotNull(
        code?.trim()?.takeIf { it.isNotEmpty() },
        description?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString("-")
    return combined.ifBlank { fallbackClassification?.trim().orEmpty() }
}

private fun extractIsoDate(rawDate: String?): String {
    val trimmed = rawDate?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    return if (ISO_DATE_PREFIX_REGEX.matches(trimmed)) {
        trimmed.take(10)
    } else {
        trimmed
    }
}
