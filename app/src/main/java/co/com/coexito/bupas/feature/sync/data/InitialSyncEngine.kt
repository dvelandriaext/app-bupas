package co.com.coexito.bupas.feature.sync.data

import co.com.coexito.bupas.core.di.IoDispatcher
import co.com.coexito.bupas.domain.shared.UserSessionProvider
import co.com.coexito.bupas.data.local.sync.SyncMetadataDao
import co.com.coexito.bupas.data.local.sync.SyncResourceStateEntity
import co.com.coexito.bupas.feature.sync.data.remote.api.InitialSyncApiService
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncManifestDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.ViaDtoPagedResponseDto
import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.feature.sync.domain.model.ResourceSyncProgress
import co.com.coexito.bupas.feature.sync.domain.model.SyncResourceStatus
import co.com.coexito.bupas.feature.sync.domain.model.SyncTriggerMode
import co.com.coexito.bupas.feature.sync.domain.repository.InitialSyncRepository
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

/**
 * Motor orquestador de sincronización inicial móvil (`/v1/sincronizacion/inicial` y `/{recurso}`).
 *
 * Garantiza:
 * - Exclusión mutua mediante [Mutex] para evitar descargas paralelas duplicadas.
 * - Paginación determinista base-1 sin parámetro `sort` bajo formato `VIA_DTO`.
 * - Persistencia incremental página a página (`O(pageSize)` en memoria) con atomicidad por `syncGenerationId`.
 * - Aislamiento por usuario autenticado y protección de borradores Outbox pendientes.
 */
@Singleton
class InitialSyncEngine private constructor(
    private val apiService: InitialSyncApiService,
    private val sessionLocalDataSource: UserSessionProvider,
    private val syncMetadataDao: SyncMetadataDao,
    private val handlers: Map<String, SyncResourceHandler>,
    private val ioDispatcher: CoroutineDispatcher,
    private val clockMillis: () -> Long,
    private val generationIdProvider: () -> String,
    private val retryDelayMillis: Long
) : InitialSyncRepository {

    @Inject
    constructor(
        apiService: InitialSyncApiService,
        sessionLocalDataSource: UserSessionProvider,
        syncMetadataDao: SyncMetadataDao,
        handlers: Map<String, @JvmSuppressWildcards SyncResourceHandler>,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ) : this(
        apiService = apiService,
        sessionLocalDataSource = sessionLocalDataSource,
        syncMetadataDao = syncMetadataDao,
        handlers = handlers,
        ioDispatcher = ioDispatcher,
        clockMillis = { System.currentTimeMillis() },
        generationIdProvider = { UUID.randomUUID().toString() },
        retryDelayMillis = DEFAULT_RETRY_DELAY_MS
    )

    internal constructor(
        apiService: InitialSyncApiService,
        sessionLocalDataSource: UserSessionProvider,
        syncMetadataDao: SyncMetadataDao,
        handlers: Map<String, SyncResourceHandler>,
        ioDispatcher: CoroutineDispatcher,
        clockMillis: () -> Long,
        generationIdProvider: () -> String
    ) : this(
        apiService = apiService,
        sessionLocalDataSource = sessionLocalDataSource,
        syncMetadataDao = syncMetadataDao,
        handlers = handlers,
        ioDispatcher = ioDispatcher,
        clockMillis = clockMillis,
        generationIdProvider = generationIdProvider,
        retryDelayMillis = 0L
    )

    private val syncMutex = Mutex()
    private val _syncState = MutableStateFlow(InitialSyncState())
    override val syncState: StateFlow<InitialSyncState> = _syncState.asStateFlow()

    override suspend fun loadPersistedSyncState() = withContext(ioDispatcher) {
        if (_syncState.value.isRunning) return@withContext
        val username = sessionLocalDataSource.sessionFlow.firstOrNull()?.username ?: return@withContext
        publishPersistedStateForUser(username)
    }

    override suspend fun synchronizeInitialData(
        mode: SyncTriggerMode
    ): Result<InitialSyncState> = withContext(ioDispatcher) {
        syncMutex.withLock {
            runCatching {
                executeSyncPipeline(mode)
            }.onFailure { error ->
                _syncState.update {
                    it.copy(
                        isRunning = false,
                        currentResourceName = null,
                        errorMessage = error.message ?: "No fue posible sincronizar los datos iniciales."
                    )
                }
            }
        }
    }

    override suspend fun syncSingleResource(resourceName: String): Result<Unit> =
        withContext(ioDispatcher) {
            syncMutex.withLock {
                runCatching {
                    val session = requireActiveSession()
                    ensureSingleOwnerHygiene(session.username)
                    val manifest = apiService.getManifest()
                    val handler = handlers[resourceName]
                        ?: throw IllegalArgumentException("Recurso no soportado: $resourceName")
                    val pageSize = resolveOptimalPageSize(manifest)
                    val generationId = generationIdProvider()
                    _syncState.update {
                        it.copy(
                            isRunning = true,
                            currentResourceName = resourceName,
                            manifestGeneratedAt = manifest.generatedAt,
                            errorMessage = null
                        )
                    }
                    syncResourcePages(
                        username = session.username,
                        handler = handler,
                        manifestGeneratedAt = manifest.generatedAt,
                        pageSize = pageSize,
                        generationId = generationId
                    )
                    publishPersistedStateForUser(session.username, manifest.generatedAt)
                    Unit
                }.onFailure { error ->
                    _syncState.update {
                        it.copy(
                            isRunning = false,
                            currentResourceName = null,
                            errorMessage = error.message
                        )
                    }
                }
            }
        }

    override suspend fun clearUserCatalogs() = withContext(ioDispatcher) {
        syncMutex.withLock {
            clearAllCatalogsInternal()
            _syncState.value = InitialSyncState()
        }
    }

    private suspend fun executeSyncPipeline(mode: SyncTriggerMode): InitialSyncState {
        val session = requireActiveSession()
        ensureSingleOwnerHygiene(session.username)

        if (mode == SyncTriggerMode.POST_LOGIN && isFreshSnapshotAvailable(session.username)) {
            publishPersistedStateForUser(session.username)
            return _syncState.value
        }

        val manifest = apiService.getManifest()
        val generationId = generationIdProvider()
        val pageSize = resolveOptimalPageSize(manifest)
        val supportedResources = manifest.resources.filter { handlers.containsKey(it.name) }

        prepareInitialProgressState(session.username, manifest, supportedResources.map { it.name })

        for (link in supportedResources) {
            val handler = handlers[link.name] ?: continue
            runCatching {
                syncResourcePages(
                    username = session.username,
                    handler = handler,
                    manifestGeneratedAt = manifest.generatedAt,
                    pageSize = pageSize,
                    generationId = generationId
                )
            }.onFailure { error ->
                markResourceFailed(
                    username = session.username,
                    resourceName = link.name,
                    manifestGeneratedAt = manifest.generatedAt,
                    generationId = generationId,
                    error = error
                )
            }
        }

        return finalizePipelineState(session.username, manifest.generatedAt)
    }

    private suspend fun syncResourcePages(
        username: String,
        handler: SyncResourceHandler,
        manifestGeneratedAt: String,
        pageSize: Int,
        generationId: String
    ) {
        var pageIndex = FIRST_PAGE_ONE_BASED
        var accumulatedItems = 0

        while (true) {
            val response = fetchPageWithRetry(handler.resourceName, pageIndex, pageSize)
            val persistedInPage = if (response.content.isNotEmpty()) {
                handler.persistPage(response.content, generationId, pageIndex)
            } else {
                0
            }
            accumulatedItems += persistedInPage

            val totalPages = response.page.totalPages.coerceAtLeast(if (response.content.isEmpty()) 0 else 1)
            val totalElements = response.page.totalElements
            val hasMore = (response.page.number + 1) < response.page.totalPages && response.content.isNotEmpty()

            val stepStatus = if (hasMore) SyncResourceStatus.IN_PROGRESS else SyncResourceStatus.COMPLETED
            if (!hasMore) {
                handler.finalizeSnapshot(generationId)
            }

            persistAndPublishResourceState(
                SyncResourceStateEntity(
                    ownerUsername = username,
                    resourceName = handler.resourceName,
                    status = stepStatus.name,
                    manifestGeneratedAt = manifestGeneratedAt,
                    syncGenerationId = generationId,
                    lastCompletedPage = pageIndex,
                    totalPages = totalPages,
                    totalElements = totalElements,
                    syncedItems = accumulatedItems,
                    lastSyncedAtEpochMs = clockMillis(),
                    errorMessage = null
                )
            )

            if (!hasMore) break
            pageIndex += 1
        }
    }

    private suspend fun fetchPageWithRetry(
        resourceName: String,
        page: Int,
        size: Int
    ): ViaDtoPagedResponseDto<JsonObject> {
        var attempt = 0
        while (true) {
            try {
                return apiService.getResourcePage(resourceName = resourceName, page = page, size = size)
            } catch (ioError: IOException) {
                if (attempt >= MAX_PAGE_RETRIES) throw ioError
                attempt += 1
                if (retryDelayMillis > 0L) {
                    delay(retryDelayMillis * attempt)
                }
            }
        }
    }

    private suspend fun requireActiveSession() =
        sessionLocalDataSource.sessionFlow.firstOrNull()
            ?.takeIf { it.isTwoFactorVerified && it.accessToken.isNotBlank() }
            ?: throw IllegalStateException("No existe una sesión autenticada activa para sincronizar.")

    private suspend fun ensureSingleOwnerHygiene(currentUsername: String) {
        val owners = syncMetadataDao.getRecordedOwners()
        val hasForeignOwner = owners.any { !it.equals(currentUsername, ignoreCase = true) }
        if (hasForeignOwner) {
            clearAllCatalogsInternal()
        }
    }

    private suspend fun clearAllCatalogsInternal() {
        handlers.values.forEach { it.clearAll() }
        syncMetadataDao.clearAllMetadata()
    }

    private suspend fun isFreshSnapshotAvailable(username: String): Boolean {
        val states = syncMetadataDao.getResourceStates(username)
        if (states.isEmpty()) return false
        val allCompleted = states.all { it.status == SyncResourceStatus.COMPLETED.name }
        if (!allCompleted) return false
        val oldestTimestamp = states.minOf { it.lastSyncedAtEpochMs }
        return (clockMillis() - oldestTimestamp) <= POST_LOGIN_FRESHNESS_MS
    }

    private suspend fun prepareInitialProgressState(
        username: String,
        manifest: SyncManifestDto,
        resourceNames: List<String>
    ) {
        val existingByName = syncMetadataDao.getResourceStates(username).associateBy { it.resourceName }
        val initialProgress = resourceNames.map { name ->
            val existing = existingByName[name]
            existing?.toDomain()?.copy(status = SyncResourceStatus.IDLE, errorMessage = null)
                ?: ResourceSyncProgress(resourceName = name, status = SyncResourceStatus.IDLE)
        }
        _syncState.value = InitialSyncState(
            isRunning = true,
            overallProgress = 0f,
            currentResourceName = resourceNames.firstOrNull(),
            manifestGeneratedAt = manifest.generatedAt,
            resources = initialProgress,
            errorMessage = null
        )
    }

    private suspend fun persistAndPublishResourceState(entity: SyncResourceStateEntity) {
        syncMetadataDao.upsertResourceState(entity)
        _syncState.update { state ->
            val updatedList = replaceOrAppendResource(state.resources, entity.toDomain())
            state.copy(
                isRunning = true,
                currentResourceName = entity.resourceName,
                overallProgress = calculateOverallProgress(updatedList),
                resources = updatedList
            )
        }
    }

    private suspend fun markResourceFailed(
        username: String,
        resourceName: String,
        manifestGeneratedAt: String,
        generationId: String,
        error: Throwable
    ) {
        val previous = syncMetadataDao.getResourceState(username, resourceName)
        val failedEntity = SyncResourceStateEntity(
            ownerUsername = username,
            resourceName = resourceName,
            status = SyncResourceStatus.FAILED.name,
            manifestGeneratedAt = manifestGeneratedAt,
            syncGenerationId = previous?.syncGenerationId ?: generationId,
            lastCompletedPage = previous?.lastCompletedPage ?: 0,
            totalPages = previous?.totalPages ?: 0,
            totalElements = previous?.totalElements ?: 0L,
            syncedItems = previous?.syncedItems ?: 0,
            lastSyncedAtEpochMs = clockMillis(),
            errorMessage = error.message ?: "Error al descargar $resourceName"
        )
        persistAndPublishResourceState(failedEntity)
    }

    private suspend fun finalizePipelineState(
        username: String,
        manifestGeneratedAt: String
    ): InitialSyncState {
        val persisted = syncMetadataDao.getResourceStates(username).map { it.toDomain() }
        val failed = persisted.filter { it.status == SyncResourceStatus.FAILED }
        val completedTimestamp = if (persisted.isNotEmpty() && failed.isEmpty()) clockMillis() else null
        val errorMsg = if (failed.isNotEmpty()) {
            "Sincronización parcial: ${failed.size} recurso(s) con error (${failed.joinToString { it.resourceName }})."
        } else {
            null
        }
        val finalState = InitialSyncState(
            isRunning = false,
            overallProgress = calculateOverallProgress(persisted),
            currentResourceName = null,
            manifestGeneratedAt = manifestGeneratedAt,
            lastCompletedAtEpochMs = completedTimestamp ?: _syncState.value.lastCompletedAtEpochMs,
            resources = persisted,
            errorMessage = errorMsg
        )
        _syncState.value = finalState
        return finalState
    }

    private suspend fun publishPersistedStateForUser(
        username: String,
        manifestGeneratedAt: String? = null
    ) {
        val persisted = syncMetadataDao.getResourceStates(username).map { it.toDomain() }
        val lastTimestamp = persisted
            .filter { it.status == SyncResourceStatus.COMPLETED && it.lastSyncedAtEpochMs > 0L }
            .maxOfOrNull { it.lastSyncedAtEpochMs }
        _syncState.value = InitialSyncState(
            isRunning = false,
            overallProgress = calculateOverallProgress(persisted),
            currentResourceName = null,
            manifestGeneratedAt = manifestGeneratedAt ?: _syncState.value.manifestGeneratedAt,
            lastCompletedAtEpochMs = lastTimestamp,
            resources = persisted,
            errorMessage = persisted.firstOrNull { it.status == SyncResourceStatus.FAILED }?.errorMessage
        )
    }

    private fun resolveOptimalPageSize(manifest: SyncManifestDto): Int {
        val maxAllowed = manifest.pageSizeMax.takeIf { it > 0 } ?: DEFAULT_PAGE_SIZE
        return OPTIMAL_PAGE_SIZE.coerceAtMost(maxAllowed).coerceAtLeast(MIN_PAGE_SIZE)
    }

    private fun replaceOrAppendResource(
        current: List<ResourceSyncProgress>,
        updated: ResourceSyncProgress
    ): List<ResourceSyncProgress> {
        val index = current.indexOfFirst { it.resourceName == updated.resourceName }
        if (index < 0) return current + updated
        return current.toMutableList().apply { set(index, updated) }
    }

    private fun calculateOverallProgress(resources: List<ResourceSyncProgress>): Float {
        if (resources.isEmpty()) return 0f
        val sum = resources.sumOf { resource ->
            when {
                resource.status == SyncResourceStatus.COMPLETED -> 1.0
                resource.totalPages > 0 ->
                    (resource.currentPage.toDouble() / resource.totalPages.toDouble()).coerceIn(0.0, 0.99)
                else -> 0.0
            }
        }
        return (sum / resources.size.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    companion object {
        private const val FIRST_PAGE_ONE_BASED = 1
        private const val MIN_PAGE_SIZE = 1
        private const val DEFAULT_PAGE_SIZE = 200
        private const val OPTIMAL_PAGE_SIZE = 500
        private const val MAX_PAGE_RETRIES = 2
        private const val DEFAULT_RETRY_DELAY_MS = 350L
        private const val POST_LOGIN_FRESHNESS_MS = 5 * 60_000L
    }
}
