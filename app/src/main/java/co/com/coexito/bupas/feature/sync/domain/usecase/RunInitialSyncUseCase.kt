package co.com.coexito.bupas.feature.sync.domain.usecase

import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.feature.sync.domain.model.SyncTriggerMode
import co.com.coexito.bupas.feature.sync.domain.repository.InitialSyncRepository
import javax.inject.Inject

class RunInitialSyncUseCase @Inject constructor(
    private val initialSyncRepository: InitialSyncRepository
) {
    suspend operator fun invoke(
        mode: SyncTriggerMode = SyncTriggerMode.POST_LOGIN
    ): Result<InitialSyncState> = initialSyncRepository.synchronizeInitialData(mode)

    suspend fun syncResource(resourceName: String): Result<Unit> =
        initialSyncRepository.syncSingleResource(resourceName)
}
