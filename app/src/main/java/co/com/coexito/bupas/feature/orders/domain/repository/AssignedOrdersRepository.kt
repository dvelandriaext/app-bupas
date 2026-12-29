package co.com.coexito.bupas.feature.orders.domain.repository

import co.com.coexito.bupas.feature.orders.domain.model.AssignedOrdersResult
import co.com.coexito.bupas.feature.orders.domain.model.OrderSearchFilter
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion

interface AssignedOrdersRepository {
    suspend fun getAssignedOrders(
        filter: OrderSearchFilter = OrderSearchFilter()
    ): Result<AssignedOrdersResult>

    suspend fun getOrderBySolicitud(numeroSolicitud: String): Result<OrdenRecoleccion>
}
