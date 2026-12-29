package co.com.coexito.bupas.feature.orders.data.remote.api

import co.com.coexito.bupas.feature.orders.data.remote.dto.BackendOrderSummaryDto
import co.com.coexito.bupas.data.remote.dto.BackendPagedResponseDto
import co.com.coexito.bupas.data.remote.dto.BranchResponseDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.OrderStatusCatalogDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.SellerInfoDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.TerritoryResponseDto
import co.com.coexito.bupas.data.remote.dto.ValidateSessionResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato REST de consulta de órdenes de recolección y sus catálogos de filtro
 * (Ejecutivo Comercial / roles administrativos), alineado con `BupasBackend`:
 * - `GET /v1/ordenes-recoleccion`
 * - `GET /v1/territorios`
 * - `GET /v1/procesos-orden/RECO/estados`
 * - `GET /v1/sucursales/cedis`
 * - `GET /v1/vendedores`
 */
interface OrderQueryApiService {

    @GET("v1/ordenes-recoleccion")
    suspend fun searchOrders(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = DEFAULT_PAGE_SIZE,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("orderStatusCode") orderStatusCode: String? = null,
        @Query("branchId") branchId: Long? = null,
        @Query("sellerId") sellerId: Long? = null,
        @Query("territoryId") territoryId: Long? = null
    ): BackendPagedResponseDto<BackendOrderSummaryDto>

    @GET("v1/territorios")
    suspend fun getTerritories(): List<TerritoryResponseDto>

    @GET("v1/procesos-orden/RECO/estados")
    suspend fun getRecoOrderStatuses(): List<OrderStatusCatalogDto>

    @GET("v1/sucursales/cedis")
    suspend fun getCedis(): List<BranchResponseDto>

    @GET("v1/vendedores/correo/{correo}")
    suspend fun getSellerByEmail(
        @Path("correo") email: String
    ): SellerInfoDto

    @GET("v1/vendedores/por-sucursal")
    suspend fun getSellersByBranch(
        @Query("codigoSucursal") branchCode: String
    ): List<SellerInfoDto>

    @GET("v1/vendedores")
    suspend fun searchSellers(
        @Query("codigoSucursal") branchCode: String? = null,
        @Query("filtro") filter: String? = null
    ): List<SellerInfoDto>

    @GET("v1/autenticacion/sesion")
    suspend fun validateSession(): ValidateSessionResponseDto

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}
