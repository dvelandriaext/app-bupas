package co.com.coexito.bupas.feature.sync.data.local

import androidx.room.withTransaction
import co.com.coexito.bupas.data.local.BupasDatabase
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstracción transaccional para garantizar atomicidad por lote/recurso
 * desacoplando los handlers de prueba de la instancia concreta de Room.
 */
interface SyncLocalTransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}

@Singleton
class RoomSyncLocalTransactionRunner @Inject constructor(
    private val database: BupasDatabase
) : SyncLocalTransactionRunner {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T =
        database.withTransaction(block)
}
