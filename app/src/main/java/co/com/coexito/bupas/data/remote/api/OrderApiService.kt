package co.com.coexito.bupas.data.remote.api

import co.com.coexito.bupas.data.remote.dto.BackendOrderDetailDto
import co.com.coexito.bupas.data.remote.dto.BackendPagedResponseDto
import co.com.coexito.bupas.data.remote.dto.OrderDto
import co.com.coexito.bupas.data.remote.dto.PrecioArticuloBupasDto
import co.com.coexito.bupas.data.remote.dto.SaveFieldCollectionRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato REST homologado con `PickupOrderController` de `BupasBackend`
 * (`/v1/ordenes-recoleccion`) para consulta de órdenes asignadas al conductor (HU-005)
 * y detalle integral (`OrderDetailResponseDTO`).
 */
interface OrderApiService {

    @GET("v1/ordenes-recoleccion/asignadas")
    suspend fun getAssignedOrders(
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("fieldStatus") fieldStatus: String? = null,
        @Query("city") city: String? = null,
        @Query("driverDocument") driverDocument: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = DEFAULT_PAGE_SIZE
    ): BackendPagedResponseDto<BackendOrderDetailDto>

    @GET("v1/ordenes-recoleccion/{idSolicitud}")
    suspend fun getOrderBySolicitud(
        @Path("idSolicitud") solicitudId: String
    ): BackendOrderDetailDto

    @GET("api/v1/mobile/clients/{nitCliente}/price-list")
    suspend fun getClientPriceList(
        @Path("nitCliente") nitCliente: String
    ): List<PrecioArticuloBupasDto> = emptyList()

    @PUT("api/v1/mobile/orders/{solicitudId}/collection")
    suspend fun saveFieldCollection(
        @Path("solicitudId") solicitudId: String,
        @Body request: SaveFieldCollectionRequestDto
    ): OrderDto

    @POST("api/v1/mobile/orders/{solicitudId}/certificate/retry")
    suspend fun retryActaContingency(
        @Path("solicitudId") solicitudId: String
    ): OrderDto

    companion object {
        const val DEFAULT_PAGE_SIZE = 50
    }
}
