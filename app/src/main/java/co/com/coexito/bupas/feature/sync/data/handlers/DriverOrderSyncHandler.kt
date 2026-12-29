package co.com.coexito.bupas.feature.sync.data.handlers

import co.com.coexito.bupas.data.local.FieldCollectionDraftDao
import co.com.coexito.bupas.feature.sync.data.local.SyncLocalTransactionRunner
import co.com.coexito.bupas.data.remote.dto.BackendOrderDetailDto
import co.com.coexito.bupas.feature.sync.data.SyncResourceHandler
import co.com.coexito.bupas.feature.sync.data.toCachedOrderEntity
import javax.inject.Inject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * Handler del recurso `ordenes` exclusivo de `CONDUCTOR_BUPAS`.
 * Persiste el snapshot actualizado de órdenes en `cached_orders` manteniendo
 * protegidos los borradores Outbox (`field_collection_drafts` con `pendingSync = 1`).
 */
class DriverOrderSyncHandler internal constructor(
    private val dao: FieldCollectionDraftDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json,
    private val clockMillis: () -> Long
) : SyncResourceHandler {

    @Inject
    constructor(
        dao: FieldCollectionDraftDao,
        transactionRunner: SyncLocalTransactionRunner,
        json: Json
    ) : this(
        dao = dao,
        transactionRunner = transactionRunner,
        json = json,
        clockMillis = { System.currentTimeMillis() }
    )
    override val resourceName: String = RESOURCE_ORDENES

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val now = clockMillis()
        val entities = items.map { item ->
            json.decodeFromJsonElement<BackendOrderDetailDto>(item)
                .toCachedOrderEntity(json = json, generationId = syncGenerationId, updatedAtEpochMs = now)
        }
        transactionRunner.runInTransaction {
            dao.upsertCachedOrders(entities)
        }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction {
            dao.deleteStaleOrdersProtectingDrafts(syncGenerationId)
        }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction {
            dao.clearCachedOrdersProtectingDrafts()
        }
    }

    companion object {
        const val RESOURCE_ORDENES = "ordenes"
    }
}
