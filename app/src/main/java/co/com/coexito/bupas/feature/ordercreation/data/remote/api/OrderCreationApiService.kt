package co.com.coexito.bupas.feature.ordercreation.data.remote.api

import co.com.coexito.bupas.data.remote.dto.BranchResponseDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.ClassificationOptionDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderRequestDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderResponseDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerDetailDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerSummaryDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.DevolutionTypeDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.OrderTypeOmDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupAddressDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupOrderLinesConfigDto
import co.com.coexito.bupas.data.remote.dto.ValidateSessionResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato HTTP online para el flujo de creación de orden de recolección BUPAS (HU-002 / SPEC-003).
 */
interface OrderCreationApiService {

    @GET("v1/autenticacion/sesion")
    suspend fun validateSession(): ValidateSessionResponseDto

    @GET("v1/sucursales/cedis")
    suspend fun getCedis(): List<BranchResponseDto>

    @GET("v1/clientes")
    suspend fun searchCustomers(
        @Query("filtro") filter: String = "",
        @Query("idVendedor") sellerId: Long? = null
    ): List<CustomerSummaryDto>

    @GET("v1/clientes/tipos-clasificacion")
    suspend fun getClassificationOptions(): List<ClassificationOptionDto>

    @GET("v1/clientes/{nit}")
    suspend fun getCustomerDetail(
        @Path("nit") nit: String
    ): CustomerDetailDto

    @GET("v1/clientes/{nit}/direcciones")
    suspend fun getCustomerAddresses(
        @Path("nit") nit: String
    ): List<PickupAddressDto>

    @GET("v1/ordenes-recoleccion/tipos-orden-om")
    suspend fun getOrderTypesOm(): List<OrderTypeOmDto>

    @GET("v1/ordenes-recoleccion/tipos-devolucion")
    suspend fun getDevolutionTypes(): List<DevolutionTypeDto>

    @GET("v1/ordenes-recoleccion/clientes/{nit}/articulos")
    suspend fun getOrderLinesConfig(
        @Path("nit") nit: String
    ): PickupOrderLinesConfigDto

    @POST("v1/ordenes-recoleccion")
    suspend fun createPickupOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreatePickupOrderRequestDto
    ): CreatePickupOrderResponseDto
}
