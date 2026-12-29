package co.com.coexito.bupas.feature.sync.domain.model


enum class SyncResourceStatus {
    IDLE,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}

enum class SyncTriggerMode {
    POST_LOGIN,
    MANUAL_REFRESH,
    RESUME_INCOMPLETE
}

data class ResourceSyncProgress(
    val resourceName: String,
    val status: SyncResourceStatus = SyncResourceStatus.IDLE,
    val syncedItems: Int = 0,
    val totalItems: Long = 0L,
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val lastSyncedAtEpochMs: Long = 0L,
    val errorMessage: String? = null
)

data class InitialSyncState(
    val isRunning: Boolean = false,
    val overallProgress: Float = 0f,
    val currentResourceName: String? = null,
    val manifestGeneratedAt: String? = null,
    val lastCompletedAtEpochMs: Long? = null,
    val resources: List<ResourceSyncProgress> = emptyList(),
    val errorMessage: String? = null
) {
    val isReadyOffline: Boolean
        get() = resources.isNotEmpty() && resources.all { it.status == SyncResourceStatus.COMPLETED }

    val hasPartialErrors: Boolean
        get() = resources.any { it.status == SyncResourceStatus.FAILED }
}
