package co.com.coexito.bupas.feature.sync.data.handlers

import co.com.coexito.bupas.data.local.sync.CustomerSyncDao
import co.com.coexito.bupas.feature.sync.data.local.SyncLocalTransactionRunner
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncCustomerDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncPickupAddressDto
import co.com.coexito.bupas.feature.sync.data.SyncResourceHandler
import co.com.coexito.bupas.feature.sync.data.toEntity
import co.com.coexito.bupas.feature.sync.data.toSellerEntities
import javax.inject.Inject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class CustomerSyncHandler @Inject constructor(
    private val dao: CustomerSyncDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_CLIENTES

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val dtos = items.map { json.decodeFromJsonElement<SyncCustomerDto>(it) }
        val customers = dtos.map { it.toEntity(syncGenerationId) }
        val sellers = dtos.flatMap { it.toSellerEntities(syncGenerationId) }
            .distinctBy { it.customerNit to it.sellerId }

        transactionRunner.runInTransaction {
            dao.upsertCustomers(customers)
            if (sellers.isNotEmpty()) {
                dao.upsertCustomerSellers(sellers)
            }
        }
        return customers.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction {
            dao.deleteStaleCustomers(syncGenerationId)
            dao.deleteStaleCustomerSellers(syncGenerationId)
        }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction {
            dao.clearCustomerSellers()
            dao.clearCustomers()
        }
    }

    companion object {
        const val RESOURCE_CLIENTES = "clientes"
    }
}

class AddressSyncHandler @Inject constructor(
    private val dao: CustomerSyncDao,
    private val transactionRunner: SyncLocalTransactionRunner,
    private val json: Json
) : SyncResourceHandler {
    override val resourceName: String = RESOURCE_DIRECCIONES

    override suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int {
        val entities = items.map {
            json.decodeFromJsonElement<SyncPickupAddressDto>(it).toEntity(syncGenerationId)
        }
        transactionRunner.runInTransaction { dao.upsertAddresses(entities) }
        return entities.size
    }

    override suspend fun finalizeSnapshot(syncGenerationId: String) {
        transactionRunner.runInTransaction { dao.deleteStaleAddresses(syncGenerationId) }
    }

    override suspend fun clearAll() {
        transactionRunner.runInTransaction { dao.clearAddresses() }
    }

    companion object {
        const val RESOURCE_DIRECCIONES = "direcciones"
    }
}
