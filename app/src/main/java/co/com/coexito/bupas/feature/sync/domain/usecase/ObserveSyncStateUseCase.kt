package co.com.coexito.bupas.feature.sync.domain.usecase

import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.feature.sync.domain.repository.InitialSyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

class ObserveSyncStateUseCase @Inject constructor(
    private val initialSyncRepository: InitialSyncRepository
) {
    operator fun invoke(): StateFlow<InitialSyncState> = initialSyncRepository.syncState

    suspend fun refreshFromStorage() {
        initialSyncRepository.loadPersistedSyncState()
    }
}
