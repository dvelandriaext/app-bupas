package co.com.coexito.bupas.feature.ordercreation.data.repository

import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderDao
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderLineCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderEntity
import co.com.coexito.bupas.feature.ordercreation.domain.model.TransientOrderSubmissionException
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomOrderCreationOutboxRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun `reenviar desde cola conserva exactamente el mismo Idempotency-Key tras timeout y marca SENT al completar`() =
        runTest(testDispatcher) {
            val dao = FakeQueuedPickupOrderDao()
            val capturedKeys = mutableListOf<String>()
            var failNext = true
            val fakeCreationRepo = object : OrderCreationRepository {
                override suspend fun getSessionContext() = throw UnsupportedOperationException()
                override suspend fun getCedis() = throw UnsupportedOperationException()
                override suspend fun searchCustomers(filter: String, sellerId: Long?) =
                    throw UnsupportedOperationException()
                override suspend fun getCustomerDetail(nit: String) = throw UnsupportedOperationException()
                override suspend fun getCustomerAddresses(nit: String) = throw UnsupportedOperationException()
                override suspend fun getOrderTypesOm() = throw UnsupportedOperationException()
                override suspend fun getOrderLinesConfig(nit: String) = throw UnsupportedOperationException()

                override suspend fun createPickupOrder(
                    command: CreatePickupOrderCommand,
                    idempotencyKey: String
                ): Result<CreatedPickupOrderResult> {
                    capturedKeys += idempotencyKey
                    return if (failNext) {
                        Result.failure(TransientOrderSubmissionException("HTTP 504 Gateway Timeout OIC", 504))
                    } else {
                        Result.success(
                            CreatedPickupOrderResult(
                                orderId = 17001L,
                                sourceOrder = "RCO_BAPUS_17001",
                                recollectionOm = "715000",
                                orderStatusCode = "ENV-ORCL",
                                orderStatusDescription = "OM_SOLICITADA",
                                processStatus = "OM_SOLICITADA",
                                integrationOutcome = "SUCCESS",
                                totalQuantity = 10L,
                                totalWeightKg = 73.0,
                                totalAmount = 180000.0,
                                errorCode = null,
                                errorDescription = null,
                                message = "OK"
                            )
                        )
                    }
                }
            }

            val outbox = RoomOrderCreationOutboxRepository(
                dao = dao,
                orderCreationRepository = fakeCreationRepo,
                json = Json { encodeDefaults = true; ignoreUnknownKeys = true },
                ioDispatcher = testDispatcher
            )

            val fixedKey = "fixed-idem-key-1234"
            outbox.enqueueOrder(
                QueuedPickupOrder(
                    idempotencyKey = fixedKey,
                    customerNit = "1005297054",
                    customerName = "DIAZ CACERES SALOMON",
                    addressSummary = "CL 12 CR 11 A 04 · SANTA MARTA",
                    cediName = "CEDI BQUILLA",
                    sellerDisplay = "339 · VENDEDOR",
                    classificationCode = "INS",
                    devolutionDescription = "Devolución por OTM y CXC",
                    orderTypeOmDescription = "REC_BAPUS_BQA",
                    totalUnits = 10,
                    estimatedWeightKg = 73.0,
                    estimatedValue = 180000.0,
                    command = CreatePickupOrderCommand(
                        nit = "1005297054",
                        classificationTypeId = 2L,
                        customerErpAddressId = 99L,
                        bupasAddressId = null,
                        branchId = 12L,
                        sellerId = 339L,
                        orderTypeOmId = 3L,
                        billingAccount = "99001",
                        alternateEmail = "correo@cliente.com",
                        devolutionTypeId = 1L,
                        observations = "Prueba",
                        lines = listOf(CreatePickupOrderLineCommand(referenceId = 10L, quantity = 10L))
                    ),
                    status = QueuedOrderStatus.PENDING,
                    retryCount = 1,
                    lastErrorMessage = "SocketTimeoutException",
                    createdAtEpochMs = 1_699_999_000_000L,
                    updatedAtEpochMs = 1_699_999_000_000L
                )
            )

            val firstRetry = outbox.resendQueuedOrder(fixedKey)
            assertTrue(firstRetry.isFailure)
            assertEquals(QueuedOrderStatus.ERROR.name, dao.getByKey(fixedKey)?.status)
            assertEquals(2, dao.getByKey(fixedKey)?.retryCount)

            failNext = false
            val secondRetry = outbox.resendQueuedOrder(fixedKey)
            assertTrue(secondRetry.isSuccess)
            assertEquals(listOf(fixedKey, fixedKey), capturedKeys)
            assertEquals(QueuedOrderStatus.SENT.name, dao.getByKey(fixedKey)?.status)
            assertEquals(17001L, dao.getByKey(fixedKey)?.createdOrderId)
        }

    private class FakeQueuedPickupOrderDao : QueuedPickupOrderDao {
        private val map = linkedMapOf<String, QueuedPickupOrderEntity>()
        private val flow = MutableStateFlow<List<QueuedPickupOrderEntity>>(emptyList())

        override fun observeAll(): Flow<List<QueuedPickupOrderEntity>> = flow

        override suspend fun getPendingOrError(): List<QueuedPickupOrderEntity> =
            map.values.filter { it.status == "PENDING" || it.status == "ERROR" }

        override suspend fun getByKey(idempotencyKey: String): QueuedPickupOrderEntity? =
            map[idempotencyKey]

        override suspend fun upsert(entity: QueuedPickupOrderEntity) {
            map[entity.idempotencyKey] = entity
            flow.value = map.values.toList()
        }

        override suspend fun deleteByKey(idempotencyKey: String) {
            map.remove(idempotencyKey)
            flow.value = map.values.toList()
        }
    }
}
