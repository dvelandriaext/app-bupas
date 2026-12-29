package co.com.coexito.bupas.feature.ordercreation.domain.repository

import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerCommercialDetail
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerSearchItem
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderLinesConfig
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem

/**
 * Repositorio netamente online para el flujo de creación de orden de recolección (SPEC-003).
 */
interface OrderCreationRepository {
    suspend fun getSessionContext(): Result<OrderCreationSessionContext>
    suspend fun getCedis(): Result<List<CediBranch>>
    suspend fun searchCustomers(filter: String, sellerId: Long?): Result<List<CustomerSearchItem>>
    suspend fun getCustomerDetail(nit: String): Result<CustomerCommercialDetail>
    suspend fun getCustomerAddresses(nit: String): Result<List<CustomerPickupAddressItem>>
    suspend fun getOrderTypesOm(): Result<List<OrderTypeOmItem>>
    suspend fun getOrderLinesConfig(nit: String): Result<OrderLinesConfig>
    suspend fun createPickupOrder(
        command: CreatePickupOrderCommand,
        idempotencyKey: String
    ): Result<CreatedPickupOrderResult>
}
