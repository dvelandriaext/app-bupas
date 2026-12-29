package co.com.coexito.bupas.feature.ordercreation.domain.repository

import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import kotlinx.coroutines.flow.Flow

interface OrderCreationOutboxRepository {
    fun observeAllQueuedOrders(): Flow<List<QueuedPickupOrder>>
    suspend fun enqueueOrder(item: QueuedPickupOrder)
    suspend fun markSent(idempotencyKey: String, created: CreatedPickupOrderResult)
    suspend fun removeQueuedOrder(idempotencyKey: String)
    suspend fun resendQueuedOrder(idempotencyKey: String): Result<CreatedPickupOrderResult>
    suspend fun resendAllPending(): Result<Int>
}
