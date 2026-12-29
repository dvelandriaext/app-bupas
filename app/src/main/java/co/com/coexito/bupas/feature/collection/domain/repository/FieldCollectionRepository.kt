package co.com.coexito.bupas.feature.collection.domain.repository

import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.domain.shared.OrdenStatus
import co.com.coexito.bupas.domain.shared.PrecioArticuloBupas
import co.com.coexito.bupas.feature.collection.domain.model.FieldCollectionSubmission
import co.com.coexito.bupas.feature.collection.domain.model.OfflineSyncSummary

interface FieldCollectionRepository {
    suspend fun getOrderBySolicitud(numeroSolicitud: String): Result<OrdenRecoleccion>

    suspend fun getClientPriceList(nitCliente: String): Result<List<PrecioArticuloBupas>> =
        Result.success(emptyList())

    suspend fun updateOrderStatus(
        numeroSolicitud: String,
        newStatus: OrdenStatus,
        observation: String? = null
    ): Result<Unit>

    suspend fun saveFieldCollection(
        submission: FieldCollectionSubmission
    ): Result<OrdenRecoleccion>

    suspend fun hasPendingOfflineDraft(numeroSolicitud: String): Boolean = false
    suspend fun getPendingSyncCount(): Int = 0
    suspend fun syncPendingCollections(): Result<OfflineSyncSummary> =
        Result.success(OfflineSyncSummary())

    fun isSimulatedOfflineMode(): Boolean = false
    fun setSimulatedOfflineMode(offline: Boolean) = Unit
}
