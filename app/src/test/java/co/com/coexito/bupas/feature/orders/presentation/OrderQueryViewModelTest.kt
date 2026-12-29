package co.com.coexito.bupas.feature.orders.presentation

import co.com.coexito.bupas.feature.orders.data.remote.FakeOrderQueryApiService
import co.com.coexito.bupas.feature.orders.data.remote.api.OrderQueryApiService
import co.com.coexito.bupas.feature.orders.data.remote.dto.BackendOrderSummaryDto
import co.com.coexito.bupas.data.remote.dto.BackendPagedResponseDto
import co.com.coexito.bupas.data.remote.dto.BranchResponseDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.OrderStatusCatalogDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.SellerInfoDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.TerritoryResponseDto
import co.com.coexito.bupas.data.remote.dto.ValidateSessionResponseDto
import co.com.coexito.bupas.feature.orders.data.repository.OrderQueryRepositoryImpl
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.feature.auth.domain.model.PasswordRecoveryResult
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.auth.domain.repository.AuthRepository
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.ObserveUserSessionUseCase
import co.com.coexito.bupas.feature.orders.domain.usecase.ValidateOrderQueryDateRangeUseCase
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderQueryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedToday = LocalDate.of(2026, 12, 28)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ejecutivo comercial carga catalogos bloquea CEDI y vendedor e invoca consulta general con branchId y sellerId`() =
        runTest(testDispatcher) {
            val spyApi = SpyOrderQueryApiService(
                delegate = FakeOrderQueryApiService(
                    networkDelayMillis = 0L,
                    todayProvider = { fixedToday }
                )
            )
            val repository = OrderQueryRepositoryImpl(
                apiService = spyApi,
                ioDispatcher = testDispatcher,
                json = Json { ignoreUnknownKeys = true }
            )
            val session = UserSession(
                userId = "13",
                username = "DIXON.MIND",
                fullName = "DIXON ENRIQUE MIND",
                email = "dixon.mind@coexito.com.co",
                role = BupasUserRole.EJECUTIVO_COMERCIAL,
                cedi = "CEDI BQUILLA",
                accessToken = "token",
                isTwoFactorVerified = true
            )
            val viewModel = OrderQueryViewModel(
                repository = repository,
                validateDateRangeUseCase = ValidateOrderQueryDateRangeUseCase(),
                observeUserSessionUseCase = ObserveUserSessionUseCase(StubAuthRepository(session)),
                fixedToday = fixedToday
            )

            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isLoadingFilters)
            assertFalse(state.isLoadingOrders)
            assertNull(state.filterErrorMessage)
            assertTrue(state.isCediLocked)
            assertTrue(state.isSellerLocked)
            assertEquals(13L, state.selectedCedi?.id)
            assertEquals(339L, state.selectedSeller?.id)
            assertEquals(3, state.cedis.size)
            assertEquals(5, state.orderStatuses.size)
            assertEquals(3, state.territories.size)

            assertEquals(1, spyApi.recordedSearchCalls.size)
            val firstCall = spyApi.recordedSearchCalls.first()
            assertEquals(0, firstCall.page)
            assertEquals(20, firstCall.size)
            assertEquals("2026-12-28", firstCall.startDate)
            assertEquals("2026-12-28", firstCall.endDate)
            assertEquals(13L, firstCall.branchId)
            assertEquals(339L, firstCall.sellerId)
            assertNull(firstCall.orderStatusCode)
            assertNull(firstCall.territoryId)
            assertEquals(1, state.orders.size)
            assertEquals(19594L, state.orders.first().solicitudId)
        }

    @Test
    fun `filtrar por estado RECO y territorio envia orderStatusCode y territoryId manteniendo bloqueos de ejecutivo`() =
        runTest(testDispatcher) {
            val spyApi = SpyOrderQueryApiService(
                delegate = FakeOrderQueryApiService(
                    networkDelayMillis = 0L,
                    todayProvider = { fixedToday }
                )
            )
            val repository = OrderQueryRepositoryImpl(
                apiService = spyApi,
                ioDispatcher = testDispatcher,
                json = Json { ignoreUnknownKeys = true }
            )
            val session = UserSession(
                userId = "13",
                username = "DIXON.MIND",
                fullName = "DIXON ENRIQUE MIND",
                email = "dixon.mind@coexito.com.co",
                role = BupasUserRole.EJECUTIVO_COMERCIAL,
                cedi = "CEDI BQUILLA",
                accessToken = "token",
                isTwoFactorVerified = true
            )
            val viewModel = OrderQueryViewModel(
                repository = repository,
                validateDateRangeUseCase = ValidateOrderQueryDateRangeUseCase(),
                observeUserSessionUseCase = ObserveUserSessionUseCase(StubAuthRepository(session)),
                fixedToday = fixedToday
            )
            advanceUntilIdle()

            val errorStatus = viewModel.uiState.value.orderStatuses.first { it.code == "ERR-SERV-OM" }
            val atlanticoTerritory = viewModel.uiState.value.territories.first { it.id == 102L }

            viewModel.onEvent(OrderQueryUiEvent.OnStartDateSelected("2026-12-27"))
            viewModel.onEvent(OrderQueryUiEvent.OnStatusSelected(errorStatus))
            viewModel.onEvent(OrderQueryUiEvent.OnTerritorySelected(atlanticoTerritory))
            viewModel.onEvent(OrderQueryUiEvent.OnSearchClick)
            advanceUntilIdle()

            assertEquals(2, spyApi.recordedSearchCalls.size)
            val secondCall = spyApi.recordedSearchCalls.last()
            assertEquals("2026-12-27", secondCall.startDate)
            assertEquals("2026-12-28", secondCall.endDate)
            assertEquals("ERR-SERV-OM", secondCall.orderStatusCode)
            assertEquals(102L, secondCall.territoryId)
            assertEquals(13L, secondCall.branchId)
            assertEquals(339L, secondCall.sellerId)
            assertEquals(1, viewModel.uiState.value.orders.size)
            assertEquals(19588L, viewModel.uiState.value.orders.first().solicitudId)
        }

    @Test
    fun `rango superior a tres meses muestra error y bloquea invocacion al endpoint`() =
        runTest(testDispatcher) {
            val spyApi = SpyOrderQueryApiService(
                delegate = FakeOrderQueryApiService(
                    networkDelayMillis = 0L,
                    todayProvider = { fixedToday }
                )
            )
            val repository = OrderQueryRepositoryImpl(
                apiService = spyApi,
                ioDispatcher = testDispatcher,
                json = Json { ignoreUnknownKeys = true }
            )
            val session = UserSession(
                userId = "13",
                username = "DIXON.MIND",
                fullName = "DIXON ENRIQUE MIND",
                email = "dixon.mind@coexito.com.co",
                role = BupasUserRole.EJECUTIVO_COMERCIAL,
                cedi = "CEDI BQUILLA",
                accessToken = "token",
                isTwoFactorVerified = true
            )
            val viewModel = OrderQueryViewModel(
                repository = repository,
                validateDateRangeUseCase = ValidateOrderQueryDateRangeUseCase(),
                observeUserSessionUseCase = ObserveUserSessionUseCase(StubAuthRepository(session)),
                fixedToday = fixedToday
            )
            advanceUntilIdle()

            viewModel.onEvent(OrderQueryUiEvent.OnStartDateSelected("2026-09-27"))
            viewModel.onEvent(OrderQueryUiEvent.OnSearchClick)
            advanceUntilIdle()

            assertNotNull(viewModel.uiState.value.dateRangeError)
            assertEquals(
                ValidateOrderQueryDateRangeUseCase.MAX_LOOKBACK_EXCEEDED_MESSAGE,
                viewModel.uiState.value.dateRangeError
            )
            assertEquals(1, spyApi.recordedSearchCalls.size)
        }

    @Test
    fun `administrador mantiene CEDI y vendedor desbloqueados para seleccionar filtros`() =
        runTest(testDispatcher) {
            val spyApi = SpyOrderQueryApiService(
                delegate = FakeOrderQueryApiService(
                    networkDelayMillis = 0L,
                    todayProvider = { fixedToday }
                )
            )
            val repository = OrderQueryRepositoryImpl(
                apiService = spyApi,
                ioDispatcher = testDispatcher,
                json = Json { ignoreUnknownKeys = true }
            )
            val session = UserSession(
                userId = "10",
                username = "ADMIN.BUPAS",
                fullName = "Administrador Bupas",
                email = "admin@coexito.com.co",
                role = BupasUserRole.ADMINISTRADOR,
                cedi = "CEDI CALI",
                accessToken = "token",
                isTwoFactorVerified = true
            )
            val viewModel = OrderQueryViewModel(
                repository = repository,
                validateDateRangeUseCase = ValidateOrderQueryDateRangeUseCase(),
                observeUserSessionUseCase = ObserveUserSessionUseCase(StubAuthRepository(session)),
                fixedToday = fixedToday
            )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isCediLocked)
            assertFalse(state.isSellerLocked)
            assertNull(state.selectedCedi)
            assertNull(state.selectedSeller)

            val caliCedi = state.cedis.first { it.id == 10L }
            viewModel.onEvent(OrderQueryUiEvent.OnCediSelected(caliCedi))
            advanceUntilIdle()

            assertEquals(10L, viewModel.uiState.value.selectedCedi?.id)
            assertEquals(1, viewModel.uiState.value.sellers.size)
            assertEquals(4412L, viewModel.uiState.value.sellers.first().id)
        }
}

private data class RecordedSearchCall(
    val page: Int,
    val size: Int,
    val startDate: String?,
    val endDate: String?,
    val orderStatusCode: String?,
    val branchId: Long?,
    val sellerId: Long?,
    val territoryId: Long?
)

private class SpyOrderQueryApiService(
    private val delegate: OrderQueryApiService
) : OrderQueryApiService {

    val recordedSearchCalls = mutableListOf<RecordedSearchCall>()

    override suspend fun searchOrders(
        page: Int,
        size: Int,
        startDate: String?,
        endDate: String?,
        orderStatusCode: String?,
        branchId: Long?,
        sellerId: Long?,
        territoryId: Long?
    ): BackendPagedResponseDto<BackendOrderSummaryDto> {
        recordedSearchCalls += RecordedSearchCall(
            page = page,
            size = size,
            startDate = startDate,
            endDate = endDate,
            orderStatusCode = orderStatusCode,
            branchId = branchId,
            sellerId = sellerId,
            territoryId = territoryId
        )
        return delegate.searchOrders(
            page = page,
            size = size,
            startDate = startDate,
            endDate = endDate,
            orderStatusCode = orderStatusCode,
            branchId = branchId,
            sellerId = sellerId,
            territoryId = territoryId
        )
    }

    override suspend fun getTerritories(): List<TerritoryResponseDto> = delegate.getTerritories()

    override suspend fun getRecoOrderStatuses(): List<OrderStatusCatalogDto> =
        delegate.getRecoOrderStatuses()

    override suspend fun getCedis(): List<BranchResponseDto> = delegate.getCedis()

    override suspend fun getSellerByEmail(email: String): SellerInfoDto =
        delegate.getSellerByEmail(email)

    override suspend fun getSellersByBranch(branchCode: String): List<SellerInfoDto> =
        delegate.getSellersByBranch(branchCode)

    override suspend fun searchSellers(branchCode: String?, filter: String?): List<SellerInfoDto> =
        delegate.searchSellers(branchCode, filter)

    override suspend fun validateSession(): ValidateSessionResponseDto = delegate.validateSession()
}

private class StubAuthRepository(
    session: UserSession?
) : AuthRepository {
    private val flow = MutableStateFlow(session)
    override val currentSession: Flow<UserSession?> = flow

    override suspend fun authenticateCredentials(
        username: String,
        password: String
    ): Result<TwoFactorChallenge> = error("Not used")

    override suspend fun verifyTwoFactorCode(
        username: String,
        code: String,
        password: String
    ): Result<UserSession> = error("Not used")

    override suspend fun requestPasswordRecovery(username: String): Result<String> = error("Not used")

    override suspend fun requestPasswordRecoveryDetail(
        username: String
    ): Result<PasswordRecoveryResult> = error("Not used")

    override suspend fun resetPassword(
        username: String,
        code: String,
        newPassword: String
    ): Result<String> = error("Not used")

    override suspend fun clearSession() = Unit
}
