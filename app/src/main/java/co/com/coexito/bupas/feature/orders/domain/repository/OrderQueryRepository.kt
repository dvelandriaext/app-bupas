package co.com.coexito.bupas.feature.orders.domain.repository

import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.orders.domain.model.OrderQueryCriteria
import co.com.coexito.bupas.feature.orders.domain.model.OrderQueryPagedResult
import co.com.coexito.bupas.feature.orders.domain.model.OrderStatusOption
import co.com.coexito.bupas.feature.orders.domain.model.SellerOption
import co.com.coexito.bupas.feature.orders.domain.model.TerritoryOption

/**
 * Repositorio para el escenario de consulta de órdenes (`GET /v1/ordenes-recoleccion`)
 * y sus catálogos de filtros (`territorios`, `procesos-orden/RECO/estados`, `sucursales/cedis`, `vendedores`).
 */
interface OrderQueryRepository {
    suspend fun searchOrders(criteria: OrderQueryCriteria): Result<OrderQueryPagedResult>
    suspend fun getCedis(): Result<List<CediBranch>>
    suspend fun getRecoOrderStatuses(): Result<List<OrderStatusOption>>
    suspend fun getTerritories(): Result<List<TerritoryOption>>
    suspend fun getSellerByEmail(email: String): Result<SellerOption>
    suspend fun getSellersByBranch(branchCode: String): Result<List<SellerOption>>
    suspend fun searchSellers(branchCode: String? = null, filter: String? = null): Result<List<SellerOption>>
    suspend fun getSessionContext(): Result<OrderCreationSessionContext>
}
