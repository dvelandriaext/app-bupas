package co.com.coexito.bupas.feature.sync.domain.repository

import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.feature.sync.domain.model.SyncTriggerMode
import kotlinx.coroutines.flow.StateFlow

interface InitialSyncRepository {
    val syncState: StateFlow<InitialSyncState>

    suspend fun loadPersistedSyncState()

    suspend fun synchronizeInitialData(
        mode: SyncTriggerMode = SyncTriggerMode.POST_LOGIN
    ): Result<InitialSyncState>

    suspend fun syncSingleResource(resourceName: String): Result<Unit>

    suspend fun clearUserCatalogs()
}
