package co.com.coexito.bupas.feature.sync.data

import co.com.coexito.bupas.data.local.CachedClientPriceListEntity
import co.com.coexito.bupas.data.local.CachedOrderEntity
import co.com.coexito.bupas.data.local.FieldCollectionDraftDao
import co.com.coexito.bupas.data.local.FieldCollectionDraftEntity
import co.com.coexito.bupas.feature.sync.data.local.SyncLocalTransactionRunner
import co.com.coexito.bupas.data.remote.dto.BackendOrderDetailDto
import co.com.coexito.bupas.feature.sync.data.handlers.DriverOrderSyncHandler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DriverOrderSyncHandlerTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `finalizeSnapshot elimina ordenes obsoletas pero protege borradores pendientes de sincronizar`() =
        runTest {
            val fakeDao = FakeFieldCollectionDraftDao()
            fakeDao.upsertCachedOrder(
                CachedOrderEntity(
                    numeroSolicitud = "SOL-OLD-NO-DRAFT",
                    orderJson = "{}",
                    updatedAtEpochMs = 100L,
                    syncGenerationId = "old-gen"
                )
            )
            fakeDao.upsertCachedOrder(
                CachedOrderEntity(
                    numeroSolicitud = "SOL-OLD-WITH-DRAFT",
                    orderJson = "{}",
                    updatedAtEpochMs = 100L,
                    syncGenerationId = "old-gen"
                )
            )
            fakeDao.upsertDraft(
                FieldCollectionDraftEntity(
                    numeroSolicitud = "SOL-OLD-WITH-DRAFT",
                    draftJson = "{}",
                    pendingSync = true,
                    updatedAtEpochMs = 200L
                )
            )

            val handler = DriverOrderSyncHandler(
                dao = fakeDao,
                transactionRunner = object : SyncLocalTransactionRunner {
                    override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
                },
                json = json,
                clockMillis = { 500L }
            )

            val newOrderJson = json.encodeToJsonElement(
                BackendOrderDetailDto(
                    solicitudId = "SOL-NEW-1",
                    recollectionOm = "OM-100",
                    orderDate = "2026-12-27"
                )
            ).jsonObject

            val count = handler.persistPage(listOf(newOrderJson), "gen-2", 1)
            handler.finalizeSnapshot("gen-2")

            assertEquals(1, count)
            assertNull(fakeDao.getCachedOrder("SOL-OLD-NO-DRAFT"))
            assertNotNull(fakeDao.getCachedOrder("SOL-OLD-WITH-DRAFT"))
            assertNotNull(fakeDao.getCachedOrder("SOL-NEW-1"))
            assertEquals("gen-2", fakeDao.getCachedOrder("SOL-NEW-1")?.syncGenerationId)
        }

    private class FakeFieldCollectionDraftDao : FieldCollectionDraftDao {
        private val orders = linkedMapOf<String, CachedOrderEntity>()
        private val drafts = linkedMapOf<String, FieldCollectionDraftEntity>()
        private val prices = linkedMapOf<String, CachedClientPriceListEntity>()

        override suspend fun upsertCachedOrder(entity: CachedOrderEntity) {
            orders[entity.numeroSolicitud.uppercase()] = entity
        }

        override suspend fun upsertCachedOrders(entities: List<CachedOrderEntity>) {
            entities.forEach { upsertCachedOrder(it) }
        }

        override suspend fun getCachedOrder(numeroSolicitud: String): CachedOrderEntity? =
            orders[numeroSolicitud.uppercase()]

        override suspend fun getAllCachedOrders(): List<CachedOrderEntity> = orders.values.toList()

        override suspend fun deleteStaleOrdersProtectingDrafts(generationId: String) {
            val protectedKeys = drafts.values.filter { it.pendingSync }.map { it.numeroSolicitud.uppercase() }.toSet()
            orders.keys.removeAll { key ->
                orders[key]?.syncGenerationId != generationId && key !in protectedKeys
            }
        }

        override suspend fun clearCachedOrdersProtectingDrafts() {
            val protectedKeys = drafts.values.filter { it.pendingSync }.map { it.numeroSolicitud.uppercase() }.toSet()
            orders.keys.removeAll { it !in protectedKeys }
        }

        override suspend fun upsertDraft(entity: FieldCollectionDraftEntity) {
            drafts[entity.numeroSolicitud.uppercase()] = entity
        }

        override suspend fun getDraft(numeroSolicitud: String): FieldCollectionDraftEntity? =
            drafts[numeroSolicitud.uppercase()]

        override suspend fun getAllPendingDrafts(): List<FieldCollectionDraftEntity> =
            drafts.values.filter { it.pendingSync }

        override suspend fun deleteDraft(numeroSolicitud: String) {
            drafts.remove(numeroSolicitud.uppercase())
        }

        override suspend fun upsertClientPriceList(entity: CachedClientPriceListEntity) {
            prices[entity.nitCliente] = entity
        }

        override suspend fun getClientPriceList(nitCliente: String): CachedClientPriceListEntity? =
            prices[nitCliente]

        override suspend fun clearClientPriceLists() {
            prices.clear()
        }
    }
}
