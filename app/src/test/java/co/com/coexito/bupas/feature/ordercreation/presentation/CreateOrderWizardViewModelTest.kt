package co.com.coexito.bupas.feature.ordercreation.presentation

import co.com.coexito.bupas.feature.ordercreation.data.remote.FakeOrderCreationApiService
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderRequestDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderResponseDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerSummaryDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.mapper.toDomain
import co.com.coexito.bupas.feature.ordercreation.data.repository.OrderCreationRepositoryImpl
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationOutboxRepository
import co.com.coexito.bupas.feature.ordercreation.domain.usecase.IsQueueableOrderErrorUseCase
import co.com.coexito.bupas.feature.ordercreation.domain.usecase.ResolveOrderTypeOmUseCase
import co.com.coexito.bupas.feature.ordercreation.domain.usecase.ValidatePickupOrderWizardUseCase
import java.net.SocketTimeoutException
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateOrderWizardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeApi: FakeOrderCreationApiService
    private lateinit var viewModel: CreateOrderWizardViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeApi = FakeOrderCreationApiService(networkDelayMillis = 0L)
        val repository = OrderCreationRepositoryImpl(
            apiService = fakeApi,
            ioDispatcher = testDispatcher,
            json = Json { ignoreUnknownKeys = true }
        )
        viewModel = CreateOrderWizardViewModel(
            repository = repository,
            resolveOrderTypeOmUseCase = ResolveOrderTypeOmUseCase(),
            validateWizardUseCase = ValidatePickupOrderWizardUseCase()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `no consulta clientes al iniciar ni con 3 o menos caracteres`() = runTest(testDispatcher) {
        var searchCalls = 0
        val spyApi = object : co.com.coexito.bupas.feature.ordercreation.data.remote.api.OrderCreationApiService by fakeApi {
            override suspend fun searchCustomers(filter: String, sellerId: Long?) =
                fakeApi.searchCustomers(filter, sellerId).also { searchCalls++ }
        }
        val spyVm = CreateOrderWizardViewModel(
            repository = OrderCreationRepositoryImpl(spyApi, testDispatcher, Json { ignoreUnknownKeys = true }),
            resolveOrderTypeOmUseCase = ResolveOrderTypeOmUseCase(),
            validateWizardUseCase = ValidatePickupOrderWizardUseCase()
        )
        advanceUntilIdle()
        assertEquals(0, searchCalls)

        spyVm.onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged("nov"))
        advanceUntilIdle()
        assertEquals(0, searchCalls)

        spyVm.onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged("nova"))
        advanceUntilIdle()
        assertEquals(1, searchCalls)
        assertTrue(spyVm.uiState.value.customers.isNotEmpty())
    }

    @Test
    fun `flujo completo online crea orden y muestra Lamina 18 Orden creada`() = runTest(testDispatcher) {
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoadingInitial)
        assertEquals(CreateOrderWizardStep.CUSTOMER_SEARCH, viewModel.uiState.value.step)
        assertTrue(viewModel.uiState.value.customers.isEmpty())

        viewModel.onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged("nova"))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.customers.isNotEmpty())

        viewModel.onEvent(CreateOrderWizardUiEvent.OnOpenCustomerDetail)
        advanceUntilIdle()
        assertEquals(CreateOrderWizardStep.CUSTOMER_DETAIL, viewModel.uiState.value.step)
        assertNotNull(viewModel.uiState.value.resolvedOrderTypeOm)

        viewModel.onEvent(CreateOrderWizardUiEvent.OnOpenAddressSelection)
        assertEquals(CreateOrderWizardStep.ADDRESS_SELECTION, viewModel.uiState.value.step)

        viewModel.onEvent(CreateOrderWizardUiEvent.OnContinueFromAddresses)
        advanceUntilIdle()
        assertEquals(CreateOrderWizardStep.ARTICLES, viewModel.uiState.value.step)
        assertTrue(viewModel.uiState.value.articles.isNotEmpty())

        val firstArticleId = viewModel.uiState.value.articles.first().referenceId
        viewModel.onEvent(CreateOrderWizardUiEvent.OnQuantityChanged(firstArticleId, 10))
        viewModel.onEvent(CreateOrderWizardUiEvent.OnContinueFromArticles)
        assertEquals(CreateOrderWizardStep.PICKUP_VALIDATION, viewModel.uiState.value.step)

        viewModel.onEvent(CreateOrderWizardUiEvent.OnConfirmValidationSuccess)
        assertEquals(CreateOrderWizardStep.CONFIRMATION, viewModel.uiState.value.step)

        viewModel.onEvent(CreateOrderWizardUiEvent.OnConfirmationChanged(true))
        viewModel.onEvent(CreateOrderWizardUiEvent.OnSubmitOrder)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CreateOrderWizardStep.ORDER_CREATED, state.step)
        assertNotNull(state.createdOrder)
        assertEquals("RCO_BAPUS_${state.createdOrder?.orderId}", state.createdOrder?.sourceOrder)
    }

    @Test
    fun `correo alterno invalido en Ficha del cliente abre Errores de validacion al validar`() = runTest(testDispatcher) {
        advanceUntilIdle()
        viewModel.onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged("nova"))
        advanceUntilIdle()
        viewModel.onEvent(CreateOrderWizardUiEvent.OnOpenCustomerDetail)
        advanceUntilIdle()

        viewModel.onEvent(CreateOrderWizardUiEvent.OnAlternateEmailChanged("logistica@"))
        viewModel.onEvent(CreateOrderWizardUiEvent.OnOpenAddressSelection)
        viewModel.onEvent(CreateOrderWizardUiEvent.OnContinueFromAddresses)
        advanceUntilIdle()

        val firstArticleId = viewModel.uiState.value.articles.first().referenceId
        viewModel.onEvent(CreateOrderWizardUiEvent.OnQuantityChanged(firstArticleId, 5))
        viewModel.onEvent(CreateOrderWizardUiEvent.OnContinueFromArticles)

        val state = viewModel.uiState.value
        assertEquals(CreateOrderWizardStep.VALIDATION_ERRORS, state.step)
        assertEquals("Formato inválido: falta el dominio.", state.emailValidationError)
    }

    @Test
    fun `falla de red al enviar orden muestra Lamina 19 Orden encolada sin conexion con misma Idempotency-Key`() = runTest(testDispatcher) {
        advanceUntilIdle()
        viewModel.onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged("nova"))
        advanceUntilIdle()
        viewModel.onEvent(CreateOrderWizardUiEvent.OnOpenCustomerDetail)
        advanceUntilIdle()
        viewModel.onEvent(CreateOrderWizardUiEvent.OnOpenAddressSelection)
        viewModel.onEvent(CreateOrderWizardUiEvent.OnContinueFromAddresses)
        advanceUntilIdle()

        val firstArticleId = viewModel.uiState.value.articles.first().referenceId
        viewModel.onEvent(CreateOrderWizardUiEvent.OnQuantityChanged(firstArticleId, 12))
        viewModel.onEvent(CreateOrderWizardUiEvent.OnContinueFromArticles)
        viewModel.onEvent(CreateOrderWizardUiEvent.OnConfirmValidationSuccess)
        viewModel.onEvent(CreateOrderWizardUiEvent.OnConfirmationChanged(true))

        val keyBeforeSubmit = viewModel.uiState.value.idempotencyKey
        fakeApi.isOfflineSimulated = true
        viewModel.onEvent(CreateOrderWizardUiEvent.OnSubmitOrder)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CreateOrderWizardStep.ORDER_QUEUED_OFFLINE, state.step)
        assertEquals(keyBeforeSubmit, state.idempotencyKey)
    }

    @Test
    fun `autoselecciona el CEDI cuyo id coincide con branchCode de la respuesta de sesion`() = runTest(testDispatcher) {
        val customApi = object : co.com.coexito.bupas.feature.ordercreation.data.remote.api.OrderCreationApiService by fakeApi {
            override suspend fun validateSession() = fakeApi.validateSession().let { response ->
                response.copy(user = response.user?.copy(branchCode = listOf("11")))
            }
        }
        val customRepo = OrderCreationRepositoryImpl(
            apiService = customApi,
            ioDispatcher = testDispatcher,
            json = Json { ignoreUnknownKeys = true }
        )
        val customVm = CreateOrderWizardViewModel(
            repository = customRepo,
            resolveOrderTypeOmUseCase = ResolveOrderTypeOmUseCase(),
            validateWizardUseCase = ValidatePickupOrderWizardUseCase()
        )
        advanceUntilIdle()

        assertEquals(11L, customVm.uiState.value.activeCedi?.id)
        assertEquals("CEDIS BOGOTÁ", customVm.uiState.value.activeCedi?.branchName)
    }

    @Test
    fun `deserializa CustomerSummaryDto cuando backend retorna clientId null`() {
        val raw = """[{"clientId":null,"nit":"1005297054","businessName":"COMERCIALIZADORA TEST","city":null}]"""
        val decoded = Json { ignoreUnknownKeys = true }
            .decodeFromString<List<CustomerSummaryDto>>(raw)
        val domain = decoded.first().toDomain()
        assertEquals("1005297054", domain.nit)
        assertEquals("COMERCIALIZADORA TEST", domain.businessName)
    }

    @Test
    fun `timeout al enviar encola la orden y al reintentar envia el mismo Idempotency-Key`() = runTest(testDispatcher) {
        val sentKeys = mutableListOf<String>()
        var failWithTimeout = true
        val timeoutApi = object : co.com.coexito.bupas.feature.ordercreation.data.remote.api.OrderCreationApiService by fakeApi {
            override suspend fun createPickupOrder(
                idempotencyKey: String,
                request: CreatePickupOrderRequestDto
            ): CreatePickupOrderResponseDto {
                sentKeys += idempotencyKey
                if (failWithTimeout) {
                    throw SocketTimeoutException("timeout al enviar a OIC")
                }
                return fakeApi.createPickupOrder(idempotencyKey, request)
            }
        }
        val inMemoryOutbox = InMemoryOrderCreationOutboxRepository()
        val repo = OrderCreationRepositoryImpl(timeoutApi, testDispatcher, Json { ignoreUnknownKeys = true })
        val vm = CreateOrderWizardViewModel(
            repository = repo,
            resolveOrderTypeOmUseCase = ResolveOrderTypeOmUseCase(),
            validateWizardUseCase = ValidatePickupOrderWizardUseCase(),
            isQueueableOrderErrorUseCase = IsQueueableOrderErrorUseCase(),
            outboxRepository = inMemoryOutbox
        )
        advanceUntilIdle()

        vm.onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged("nova"))
        advanceUntilIdle()
        vm.onEvent(CreateOrderWizardUiEvent.OnOpenCustomerDetail)
        advanceUntilIdle()
        vm.onEvent(CreateOrderWizardUiEvent.OnOpenAddressSelection)
        vm.onEvent(CreateOrderWizardUiEvent.OnContinueFromAddresses)
        advanceUntilIdle()
        val firstArticleId = vm.uiState.value.articles.first().referenceId
        vm.onEvent(CreateOrderWizardUiEvent.OnQuantityChanged(firstArticleId, 8))
        vm.onEvent(CreateOrderWizardUiEvent.OnContinueFromArticles)
        vm.onEvent(CreateOrderWizardUiEvent.OnConfirmValidationSuccess)
        vm.onEvent(CreateOrderWizardUiEvent.OnConfirmationChanged(true))

        val originalKey = vm.uiState.value.idempotencyKey
        vm.onEvent(CreateOrderWizardUiEvent.OnSubmitOrder)
        advanceUntilIdle()

        assertEquals(CreateOrderWizardStep.ORDER_QUEUED_OFFLINE, vm.uiState.value.step)
        assertEquals(originalKey, vm.uiState.value.idempotencyKey)
        assertEquals(1, inMemoryOutbox.items.size)
        assertEquals(originalKey, inMemoryOutbox.items[originalKey]?.idempotencyKey)
        assertEquals(QueuedOrderStatus.PENDING, inMemoryOutbox.items[originalKey]?.status)

        failWithTimeout = false
        vm.onEvent(CreateOrderWizardUiEvent.OnSubmitOrder)
        advanceUntilIdle()

        assertEquals(CreateOrderWizardStep.ORDER_CREATED, vm.uiState.value.step)
        assertEquals(listOf(originalKey, originalKey), sentKeys)
        assertEquals(QueuedOrderStatus.SENT, inMemoryOutbox.items[originalKey]?.status)
    }

    private class InMemoryOrderCreationOutboxRepository : OrderCreationOutboxRepository {
        val items = linkedMapOf<String, QueuedPickupOrder>()
        private val flow = MutableStateFlow<List<QueuedPickupOrder>>(emptyList())

        override fun observeAllQueuedOrders(): Flow<List<QueuedPickupOrder>> = flow

        override suspend fun enqueueOrder(item: QueuedPickupOrder) {
            items[item.idempotencyKey] = item
            flow.value = items.values.toList()
        }

        override suspend fun markSent(idempotencyKey: String, created: CreatedPickupOrderResult) {
            val current = items[idempotencyKey] ?: return
            items[idempotencyKey] = current.copy(
                status = QueuedOrderStatus.SENT,
                createdOrderId = created.orderId,
                createdSourceOrder = created.sourceOrder,
                lastErrorMessage = null
            )
            flow.value = items.values.toList()
        }

        override suspend fun removeQueuedOrder(idempotencyKey: String) {
            items.remove(idempotencyKey)
            flow.value = items.values.toList()
        }

        override suspend fun resendQueuedOrder(idempotencyKey: String): Result<CreatedPickupOrderResult> =
            Result.failure(UnsupportedOperationException())

        override suspend fun resendAllPending(): Result<Int> = Result.success(0)
    }
}
