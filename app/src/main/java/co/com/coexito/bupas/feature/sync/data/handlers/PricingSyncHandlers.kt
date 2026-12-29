package co.com.coexito.bupas.feature.sync.data.handlers

import co.com.coexito.bupas.data.local.sync.PricingSyncDao
import co.com.coexito.bupas.feature.sync.data.local.SyncLocalTransactionRunner
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncPriceListDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncReferenceDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncReferencePriceListDto
import co.com.coexito.bupas.feature.sync.data.SyncResourceHandler
import co.com.coexito.bupas.feature.sync.data.toEntity
import javax.inject.Inject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class PriceListSyncHandler @Inject constructor(
    private val dao: PricingSyncDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_LISTAS_PRECIO

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map { json.decodeFromJsonElement<SyncPriceListDto>(it).toEntity(syncGenerationId) }
        transactionRunner.runInTransaction { dao.upsertPriceLists(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStalePriceLists(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearPriceLists() }
    }

    companion object {
        const val RESOURCE_LISTAS_PRECIO = "listas-precio"
    }
}

class ReferenceSyncHandler @Inject constructor(
    private val dao: PricingSyncDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_REFERENCIAS

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map { json.decodeFromJsonElement<SyncReferenceDto>(it).toEntity(syncGenerationId) }
        transactionRunner.runInTransaction { dao.upsertReferences(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleReferences(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearReferences() }
    }

    companion object {
        const val RESOURCE_REFERENCIAS = "referencias"
    }
}

class ReferencePriceListSyncHandler @Inject constructor(
    private val dao: PricingSyncDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_REFERENCIAS_LISTAS

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map {
            json.decodeFromJsonElement<SyncReferencePriceListDto>(it).toEntity(syncGenerationId)
        }
        transactionRunner.runInTransaction { dao.upsertReferencePriceLists(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleReferencePriceLists(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearReferencePriceLists() }
    }

    companion object {
        const val RESOURCE_REFERENCIAS_LISTAS = "referencias-listas"
    }
}
