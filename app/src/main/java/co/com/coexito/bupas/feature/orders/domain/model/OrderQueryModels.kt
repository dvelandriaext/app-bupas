package co.com.coexito.bupas.feature.orders.domain.model

import co.com.coexito.bupas.domain.shared.ArticuloBupas
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.domain.shared.OrdenStatus

/**
 * Territorio comercial activo para filtro de consulta (`GET /v1/territorios`).
 */
data class TerritoryOption(
    val id: Long,
    val name: String,
    val number: String
) {
    val displayLabel: String
        get() = if (number.isNotBlank()) "$number - $name" else name
}

/**
 * Estado de orden activo por proceso `RECO` (`GET /v1/procesos-orden/RECO/estados`).
 */
data class OrderStatusOption(
    val id: Long,
    val code: String,
    val description: String
)

/**
 * Vendedor / Ejecutivo Comercial para filtros (`GET /v1/vendedores`).
 */
data class SellerOption(
    val id: Long,
    val code: String,
    val fullName: String,
    val cediId: Long?,
    val cediCode: String,
    val cediName: String
) {
    val displayLabel: String
        get() = listOfNotNull(
            code.takeIf { it.isNotBlank() },
            fullName.takeIf { it.isNotBlank() }
        ).joinToString(" - ")
}

/**
 * Criterios de búsqueda paginada para `GET /v1/ordenes-recoleccion`.
 */
data class OrderQueryCriteria(
    val startDate: String,
    val endDate: String,
    val orderStatusCode: String? = null,
    val branchId: Long? = null,
    val sellerId: Long? = null,
    val territoryId: Long? = null,
    val page: Int = 0,
    val size: Int = DEFAULT_PAGE_SIZE
) {
    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}

/**
 * Resumen de orden retornado por `GET /v1/ordenes-recoleccion` (`OrderSummaryResponseDTO`).
 */
data class OrderQuerySummary(
    val solicitudId: Long,
    val recollectionOm: String,
    val orderDate: String,
    val scheduledPickupDate: String,
    val orderStatusCode: String,
    val orderStatusDescription: String,
    val fieldCollectionStatus: String?,
    val branchLabel: String,
    val sellerLabel: String,
    val territoryName: String,
    val customerNit: String,
    val customerName: String,
    val pickupAddress: String,
    val department: String,
    val city: String,
    val devolutionTypeDescription: String,
    val totalRequestedQuantity: Long,
    val totalWeightKg: Double,
    val totalOrderValue: Double,
    val actaNumber: String?,
    val integrationError: Boolean
) {
    val numeroSolicitud: String
        get() = solicitudId.toString()

    /**
     * Proyección hacia [OrdenRecoleccion] para reutilizar contadores del Dashboard `Inicio`
     * y pestaña `Actas` sin invocar endpoints exclusivos del Conductor.
     */
    fun toDashboardOrder(): OrdenRecoleccion {
        val mappedStatus = resolveDashboardStatus()
        return OrdenRecoleccion(
            numeroSolicitud = solicitudId.toString(),
            identificadorOm = recollectionOm.ifBlank { "-" },
            cedi = branchLabel.ifBlank { "-" },
            fechaRecoleccion = orderDate.ifBlank { scheduledPickupDate },
            nitCliente = customerNit,
            razonSocialCliente = customerName,
            direccionRecogida = pickupAddress,
            departamento = department,
            ciudad = city,
            vendedor = sellerLabel,
            tipoDevolucion = devolutionTypeDescription,
            observacionesIniciales = "",
            estado = mappedStatus,
            articulos = if (totalRequestedQuantity > 0L) {
                listOf(
                    ArticuloBupas(
                        codigoArticulo = "RESUMEN",
                        descripcion = "Total solicitado",
                        cantidadInicial = totalRequestedQuantity.toInt(),
                        cantidadActa = if (mappedStatus == OrdenStatus.RECOLECCION_REALIZADA) {
                            totalRequestedQuantity.toInt()
                        } else {
                            null
                        },
                        pesoUnitarioKg = if (totalRequestedQuantity > 0L) {
                            totalWeightKg / totalRequestedQuantity.toDouble()
                        } else {
                            0.0
                        },
                        valorCompraUnitario = if (totalRequestedQuantity > 0L) {
                            totalOrderValue / totalRequestedQuantity.toDouble()
                        } else {
                            0.0
                        }
                    )
                )
            } else {
                emptyList()
            },
            numeroActaGenerada = actaNumber
        )
    }

    private fun resolveDashboardStatus(): OrdenStatus {
        val rawField = fieldCollectionStatus?.trim()?.uppercase().orEmpty()
        return OrdenStatus.entries.firstOrNull { it.name == rawField }
            ?: if (integrationError) OrdenStatus.NO_RECOLECTADA else OrdenStatus.ORDEN_ASIGNADA
    }
}

/**
 * Página de resultados de `GET /v1/ordenes-recoleccion`.
 */
data class OrderQueryPagedResult(
    val items: List<OrderQuerySummary>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int
) {
    val hasPreviousPage: Boolean get() = page > 0
    val hasNextPage: Boolean get() = page + 1 < totalPages
}
