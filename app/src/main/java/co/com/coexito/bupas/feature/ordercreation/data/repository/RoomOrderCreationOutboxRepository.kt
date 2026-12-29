package co.com.coexito.bupas.feature.ordercreation.data.repository

import co.com.coexito.bupas.core.di.IoDispatcher
import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderDao
import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderEntity
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderRequestDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.mapper.toCommand
import co.com.coexito.bupas.feature.ordercreation.data.remote.mapper.toDto
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationOutboxRepository
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Cola persistente Outbox en Room para órdenes cuya creación falló por red/timeout,
 * garantizando que todo reintento conserve exactamente el mismo `Idempotency-Key`.
 */
@Singleton
class RoomOrderCreationOutboxRepository @Inject constructor(
    private val dao: QueuedPickupOrderDao,
    private val orderCreationRepository: OrderCreationRepository,
    private val json: Json,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : OrderCreationOutboxRepository {

    override fun observeAllQueuedOrders(): Flow<List<QueuedPickupOrder>> =
        dao.observeAll().map { entities -> entities.mapNotNull { it.toDomainOrNull() } }

    override suspend fun enqueueOrder(item: QueuedPickupOrder) = withContext(ioDispatcher) {
        val existing = dao.getByKey(item.idempotencyKey)
        val now = System.currentTimeMillis()
        val payloadJson = json.encodeToString(item.command.toDto())
        dao.upsert(
            QueuedPickupOrderEntity(
                idempotencyKey = item.idempotencyKey,
                customerNit = item.customerNit,
                customerName = item.customerName,
                addressSummary = item.addressSummary,
                cediName = item.cediName,
                sellerDisplay = item.sellerDisplay,
                classificationCode = item.classificationCode,
                devolutionDescription = item.devolutionDescription,
                orderTypeOmDescription = item.orderTypeOmDescription,
                totalUnits = item.totalUnits,
                estimatedWeightKg = item.estimatedWeightKg,
                estimatedValue = item.estimatedValue,
                payloadJson = payloadJson,
                status = item.status.name,
                retryCount = existing?.retryCount?.coerceAtLeast(item.retryCount) ?: item.retryCount,
                lastErrorMessage = item.lastErrorMessage,
                createdAtEpochMs = existing?.createdAtEpochMs ?: item.createdAtEpochMs.takeIf { it > 0L } ?: now,
                updatedAtEpochMs = now,
                createdOrderId = existing?.createdOrderId ?: item.createdOrderId,
                createdSourceOrder = existing?.createdSourceOrder ?: item.createdSourceOrder
            )
        )
    }

    override suspend fun markSent(idempotencyKey: String, created: CreatedPickupOrderResult) =
        withContext(ioDispatcher) {
            val existing = dao.getByKey(idempotencyKey) ?: return@withContext
            dao.upsert(
                existing.copy(
                    status = QueuedOrderStatus.SENT.name,
                    lastErrorMessage = null,
                    updatedAtEpochMs = System.currentTimeMillis(),
                    createdOrderId = created.orderId,
                    createdSourceOrder = created.sourceOrder
                )
            )
        }

    override suspend fun removeQueuedOrder(idempotencyKey: String) = withContext(ioDispatcher) {
        dao.deleteByKey(idempotencyKey)
    }

    override suspend fun resendQueuedOrder(idempotencyKey: String): Result<CreatedPickupOrderResult> =
        withContext(ioDispatcher) {
            val entity = dao.getByKey(idempotencyKey)
                ?: return@withContext Result.failure(IllegalStateException("Orden no encontrada en la cola."))
            val command = runCatching {
                json.decodeFromString<CreatePickupOrderRequestDto>(entity.payloadJson).toCommand()
            }.getOrElse { error ->
                return@withContext Result.failure(
                    IllegalStateException("No se pudo reconstruir el payload encolado.", error)
                )
            }
            val result = orderCreationRepository.createPickupOrder(
                command = command,
                idempotencyKey = entity.idempotencyKey
            )
            val now = System.currentTimeMillis()
            result.onSuccess { created ->
                dao.upsert(
                    entity.copy(
                        status = QueuedOrderStatus.SENT.name,
                        retryCount = entity.retryCount + 1,
                        lastErrorMessage = null,
                        updatedAtEpochMs = now,
                        createdOrderId = created.orderId,
                        createdSourceOrder = created.sourceOrder
                    )
                )
            }.onFailure { error ->
                dao.upsert(
                    entity.copy(
                        status = QueuedOrderStatus.ERROR.name,
                        retryCount = entity.retryCount + 1,
                        lastErrorMessage = error.message ?: "Error al reintentar envío.",
                        updatedAtEpochMs = now
                    )
                )
            }
            result
        }

    override suspend fun resendAllPending(): Result<Int> = withContext(ioDispatcher) {
        val pending = dao.getPendingOrError()
        var sentCount = 0
        var lastError: Throwable? = null
        for (item in pending) {
            val res = resendQueuedOrder(item.idempotencyKey)
            if (res.isSuccess) {
                sentCount++
            } else {
                lastError = res.exceptionOrNull()
            }
        }
        if (sentCount > 0 || lastError == null) {
            Result.success(sentCount)
        } else {
            Result.failure(lastError)
        }
    }

    private fun QueuedPickupOrderEntity.toDomainOrNull(): QueuedPickupOrder? {
        val command = runCatching {
            json.decodeFromString<CreatePickupOrderRequestDto>(payloadJson).toCommand()
        }.getOrNull() ?: return null
        val parsedStatus = runCatching { QueuedOrderStatus.valueOf(status) }
            .getOrDefault(QueuedOrderStatus.PENDING)
        return QueuedPickupOrder(
            idempotencyKey = idempotencyKey,
            customerNit = customerNit,
            customerName = customerName,
            addressSummary = addressSummary,
            cediName = cediName,
            sellerDisplay = sellerDisplay,
            classificationCode = classificationCode,
            devolutionDescription = devolutionDescription,
            orderTypeOmDescription = orderTypeOmDescription,
            totalUnits = totalUnits,
            estimatedWeightKg = estimatedWeightKg,
            estimatedValue = estimatedValue,
            command = command,
            status = parsedStatus,
            retryCount = retryCount,
            lastErrorMessage = lastErrorMessage,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            createdOrderId = createdOrderId,
            createdSourceOrder = createdSourceOrder
        )
    }
}
