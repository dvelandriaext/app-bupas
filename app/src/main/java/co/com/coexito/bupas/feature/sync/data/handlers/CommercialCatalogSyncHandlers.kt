package co.com.coexito.bupas.feature.sync.data.handlers

import co.com.coexito.bupas.data.local.sync.CommercialCatalogDao
import co.com.coexito.bupas.feature.sync.data.local.SyncLocalTransactionRunner
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncBranchDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncClassificationTypeDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncDevolutionTypeDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncOrderTypeDto
import co.com.coexito.bupas.feature.sync.data.SyncResourceHandler
import co.com.coexito.bupas.feature.sync.data.toEntity
import javax.inject.Inject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class BranchSyncHandler @Inject constructor(
    private val dao: CommercialCatalogDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_SUCURSALES

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map { json.decodeFromJsonElement<SyncBranchDto>(it).toEntity(syncGenerationId) }
        transactionRunner.runInTransaction { dao.upsertBranches(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleBranches(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearBranches() }
    }

    companion object {
        const val RESOURCE_SUCURSALES = "sucursales"
    }
}

class ClassificationTypeSyncHandler @Inject constructor(
    private val dao: CommercialCatalogDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_TIPOS_CLASIFICACION

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map {
            json.decodeFromJsonElement<SyncClassificationTypeDto>(it).toEntity(syncGenerationId)
        }
        transactionRunner.runInTransaction { dao.upsertClassificationTypes(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleClassificationTypes(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearClassificationTypes() }
    }

    companion object {
        const val RESOURCE_TIPOS_CLASIFICACION = "tipos-clasificacion"
    }
}

class OrderTypeSyncHandler @Inject constructor(
    private val dao: CommercialCatalogDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_TIPOS_ORDEN

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map { json.decodeFromJsonElement<SyncOrderTypeDto>(it).toEntity(syncGenerationId) }
        transactionRunner.runInTransaction { dao.upsertOrderTypes(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleOrderTypes(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearOrderTypes() }
    }

    companion object {
        const val RESOURCE_TIPOS_ORDEN = "tipos-orden"
    }
}

class DevolutionTypeSyncHandler @Inject constructor(
    private val dao: CommercialCatalogDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_TIPOS_DEVOLUCION

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map {
            json.decodeFromJsonElement<SyncDevolutionTypeDto>(it).toEntity(syncGenerationId)
        }
        transactionRunner.runInTransaction { dao.upsertDevolutionTypes(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleDevolutionTypes(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearDevolutionTypes() }
    }

    companion object {
        const val RESOURCE_TIPOS_DEVOLUCION = "tipos-devolucion"
    }
}
