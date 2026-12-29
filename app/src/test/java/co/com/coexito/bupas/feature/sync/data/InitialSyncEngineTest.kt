package co.com.coexito.bupas.feature.sync.data

import co.com.coexito.bupas.feature.auth.data.local.SessionLocalDataSource
import co.com.coexito.bupas.data.local.sync.SyncMetadataDao
import co.com.coexito.bupas.data.local.sync.SyncResourceStateEntity
import co.com.coexito.bupas.feature.sync.data.remote.api.InitialSyncApiService
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncManifestDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncResourceLinkDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.ViaDtoPageMetadataDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.ViaDtoPagedResponseDto
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.feature.sync.domain.model.SyncResourceStatus
import co.com.coexito.bupas.feature.sync.domain.model.SyncTriggerMode
import co.com.coexito.bupas.domain.shared.UserSession
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InitialSyncEngineTest {

    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun `descarga manifiesto y pagina en base-1 formato VIA_DTO y finaliza snapshot atomicamente`() =
        runTest(testDispatcher) {
            val requestedPages = mutableListOf<Pair<String, Int>>()
            val api = object : InitialSyncApiService {
                override suspend fun getManifest() = SyncManifestDto(
                    generatedAt = "2026-12-27T10:00:00-05:00",
                    pageSizeDefault = 200,
                    pageSizeMax = 1000,
                    resources = listOf(
                        SyncResourceLinkDto("clientes", "/api/v1/sincronizacion/inicial/clientes"),
                        SyncResourceLinkDto("recurso-futuro", "/api/v1/sincronizacion/inicial/recurso-futuro")
                    )
                )

                override suspend fun getResourcePage(
                    resourceName: String,
                    page: Int,
                    size: Int
                ): ViaDtoPagedResponseDto<JsonObject> {
                    requestedPages.add(resourceName to page)
                    assertEquals(500, size)
                    val zeroBased = page - 1
                    val item = buildJsonObject { put("id", page) }
                    return ViaDtoPagedResponseDto(
                        content = listOf(item),
                        page = ViaDtoPageMetadataDto(
                            size = size,
                            number = zeroBased,
                            totalElements = 2L,
                            totalPages = 2
                        )
                    )
                }
            }

            val clientesHandler = RecordingSyncHandler("clientes")
            val metadataDao = InMemorySyncMetadataDao()
            val engine = createEngine(api, metadataDao, mapOf("clientes" to clientesHandler))

            val result = engine.synchronizeInitialData(SyncTriggerMode.MANUAL_REFRESH).getOrThrow()

            assertEquals(listOf("clientes" to 1, "clientes" to 2), requestedPages)
            assertEquals(2, clientesHandler.persistedPages.size)
            assertEquals(listOf("gen-1"), clientesHandler.finalizedGenerations)
            assertTrue(result.isReadyOffline)
            assertFalse(result.hasPartialErrors)
            assertEquals(SyncResourceStatus.COMPLETED, result.resources.single().status)
            assertEquals(2, result.resources.single().syncedItems)
        }

    @Test
    fun `fallo en pagina 2 no ejecuta finalizeSnapshot y conserva snapshot previo intacto`() =
        runTest(testDispatcher) {
            val api = object : InitialSyncApiService {
                override suspend fun getManifest() = SyncManifestDto(
                    generatedAt = "2026-12-27T10:00:00-05:00",
                    pageSizeDefault = 200,
                    pageSizeMax = 1000,
                    resources = listOf(
                        SyncResourceLinkDto("clientes", "/api/v1/sincronizacion/inicial/clientes"),
                        SyncResourceLinkDto("sucursales", "/api/v1/sincronizacion/inicial/sucursales")
                    )
                )

                override suspend fun getResourcePage(
                    resourceName: String,
                    page: Int,
                    size: Int
                ): ViaDtoPagedResponseDto<JsonObject> {
                    if (resourceName == "clientes" && page == 2) {
                        throw IOException("Timeout simulado en página 2")
                    }
                    return ViaDtoPagedResponseDto(
                        content = listOf(buildJsonObject { put("id", page) }),
                        page = ViaDtoPageMetadataDto(
                            size = size,
                            number = page - 1,
                            totalElements = if (resourceName == "clientes") 2L else 1L,
                            totalPages = if (resourceName == "clientes") 2 else 1
                        )
                    )
                }
            }

            val clientesHandler = RecordingSyncHandler("clientes")
            val sucursalesHandler = RecordingSyncHandler("sucursales")
            val metadataDao = InMemorySyncMetadataDao()
            val engine = createEngine(
                api,
                metadataDao,
                mapOf("clientes" to clientesHandler, "sucursales" to sucursalesHandler)
            )

            val result = engine.synchronizeInitialData(SyncTriggerMode.MANUAL_REFRESH).getOrThrow()

            assertTrue(clientesHandler.finalizedGenerations.isEmpty())
            assertEquals(listOf("gen-1"), sucursalesHandler.finalizedGenerations)
            assertTrue(result.hasPartialErrors)
            assertEquals(
                SyncResourceStatus.FAILED,
                result.resources.first { it.resourceName == "clientes" }.status
            )
            assertEquals(
                SyncResourceStatus.COMPLETED,
                result.resources.first { it.resourceName == "sucursales" }.status
            )
        }

    @Test
    fun `cambio de usuario limpia catalogos previos antes de sincronizar nuevo alcance`() =
        runTest(testDispatcher) {
            val sessionFlow = MutableStateFlow<UserSession?>(sampleSession("EJECUTIVO_A"))
            val api = object : InitialSyncApiService {
                override suspend fun getManifest() = SyncManifestDto(
                    generatedAt = "2026-12-27T10:00:00-05:00",
                    pageSizeDefault = 200,
                    pageSizeMax = 200,
                    resources = listOf(SyncResourceLinkDto("sucursales", "/api/v1/sincronizacion/inicial/sucursales"))
                )

                override suspend fun getResourcePage(
                    resourceName: String,
                    page: Int,
                    size: Int
                ) = ViaDtoPagedResponseDto(
                    content = listOf(buildJsonObject { put("id", 1) }),
                    page = ViaDtoPageMetadataDto(size = size, number = 0, totalElements = 1L, totalPages = 1)
                )
            }
            val handler = RecordingSyncHandler("sucursales")
            val metadataDao = InMemorySyncMetadataDao()
            val sessionDs = FakeSessionDataSource(sessionFlow)
            var genCounter = 0
            val engine = InitialSyncEngine(
                apiService = api,
                sessionLocalDataSource = sessionDs,
                syncMetadataDao = metadataDao,
                handlers = mapOf("sucursales" to handler),
                ioDispatcher = testDispatcher,
                clockMillis = { 1_000_000L },
                generationIdProvider = { "gen-${++genCounter}" }
            )

            engine.synchronizeInitialData(SyncTriggerMode.POST_LOGIN).getOrThrow()
            assertEquals(0, handler.clearCount)

            sessionFlow.value = sampleSession("EJECUTIVO_B")
            engine.synchronizeInitialData(SyncTriggerMode.POST_LOGIN).getOrThrow()

            assertEquals(1, handler.clearCount)
            assertEquals(listOf("EJECUTIVO_B"), metadataDao.getRecordedOwners())
        }

    @Test
    fun `llamadas concurrentes de POST_LOGIN se serializan con Mutex y evitan descargas duplicadas`() =
        runTest(testDispatcher) {
            var manifestCalls = 0
            var clock = 1_000_000L
            val api = object : InitialSyncApiService {
                override suspend fun getManifest(): SyncManifestDto {
                    manifestCalls += 1
                    delay(50L)
                    return SyncManifestDto(
                        generatedAt = "2026-12-27T10:00:00-05:00",
                        pageSizeDefault = 200,
                        pageSizeMax = 200,
                        resources = listOf(SyncResourceLinkDto("sucursales", "/api/v1/sincronizacion/inicial/sucursales"))
                    )
                }

                override suspend fun getResourcePage(
                    resourceName: String,
                    page: Int,
                    size: Int
                ) = ViaDtoPagedResponseDto(
                    content = listOf(buildJsonObject { put("id", 1) }),
                    page = ViaDtoPageMetadataDto(size = size, number = 0, totalElements = 1L, totalPages = 1)
                )
            }
            val handler = RecordingSyncHandler("sucursales")
            val metadataDao = InMemorySyncMetadataDao()
            val engine = InitialSyncEngine(
                apiService = api,
                sessionLocalDataSource = FakeSessionDataSource(MutableStateFlow(sampleSession("USER1"))),
                syncMetadataDao = metadataDao,
                handlers = mapOf("sucursales" to handler),
                ioDispatcher = testDispatcher,
                clockMillis = { clock },
                generationIdProvider = { "gen-1" }
            )

            val first = async { engine.synchronizeInitialData(SyncTriggerMode.POST_LOGIN) }
            val second = async { engine.synchronizeInitialData(SyncTriggerMode.POST_LOGIN) }
            listOf(first, second).awaitAll()

            assertEquals(1, manifestCalls)
        }

    private fun createEngine(
        api: InitialSyncApiService,
        metadataDao: SyncMetadataDao,
        handlers: Map<String, SyncResourceHandler>
    ): InitialSyncEngine {
        var genCounter = 0
        return InitialSyncEngine(
            apiService = api,
            sessionLocalDataSource = FakeSessionDataSource(MutableStateFlow(sampleSession("EJECUTIVO_TEST"))),
            syncMetadataDao = metadataDao,
            handlers = handlers,
            ioDispatcher = testDispatcher,
            clockMillis = { 1_000_000L },
            generationIdProvider = { "gen-${++genCounter}" }
        )
    }

    private fun sampleSession(username: String) = UserSession(
        userId = "10",
        username = username,
        fullName = "Usuario Prueba",
        email = "prueba@coexito.com.co",
        role = BupasUserRole.EJECUTIVO_COMERCIAL,
        cedi = "CEDI CALI",
        accessToken = "bearer-token-test",
        isTwoFactorVerified = true
    )

    private class RecordingSyncHandler(
        override val resourceName: String
    ) : SyncResourceHandler {
        val persistedPages = mutableListOf<Pair<Int, List<JsonObject>>>()
        val finalizedGenerations = mutableListOf<String>()
        var clearCount = 0

        override suspend fun persistPage(
            items: List<JsonObject>,
            syncGenerationId: String,
            pageIndexOneBased: Int
        ): Int {
            persistedPages.add(pageIndexOneBased to items)
            return items.size
        }

        override suspend fun finalizeSnapshot(syncGenerationId: String) {
            finalizedGenerations.add(syncGenerationId)
        }

        override suspend fun clearAll() {
            clearCount += 1
        }
    }

    private class FakeSessionDataSource(
        private val flow: MutableStateFlow<UserSession?>
    ) : SessionLocalDataSource {
        override val sessionFlow: Flow<UserSession?> = flow.asStateFlow()
        override suspend fun saveSession(session: UserSession) { flow.value = session }
        override suspend fun clearSession() { flow.value = null }
    }

    private class InMemorySyncMetadataDao : SyncMetadataDao {
        private val records = MutableStateFlow<List<SyncResourceStateEntity>>(emptyList())

        override suspend fun upsertResourceState(entity: SyncResourceStateEntity) {
            val mutable = records.value.toMutableList()
            val idx = mutable.indexOfFirst {
                it.ownerUsername.equals(entity.ownerUsername, ignoreCase = true) &&
                    it.resourceName == entity.resourceName
            }
            if (idx >= 0) mutable[idx] = entity else mutable.add(entity)
            records.value = mutable
        }

        override fun observeResourceStates(username: String): Flow<List<SyncResourceStateEntity>> =
            records.map { list -> list.filter { it.ownerUsername.equals(username, ignoreCase = true) } }

        override suspend fun getResourceStates(username: String): List<SyncResourceStateEntity> =
            records.value.filter { it.ownerUsername.equals(username, ignoreCase = true) }

        override suspend fun getResourceState(
            username: String,
            resourceName: String
        ): SyncResourceStateEntity? = records.value.firstOrNull {
            it.ownerUsername.equals(username, ignoreCase = true) && it.resourceName == resourceName
        }

        override suspend fun getRecordedOwners(): List<String> =
            records.value.map { it.ownerUsername }.distinct()

        override suspend fun clearAllMetadata() {
            records.value = emptyList()
        }
    }
}
