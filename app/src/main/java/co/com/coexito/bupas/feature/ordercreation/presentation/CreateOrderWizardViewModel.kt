package co.com.coexito.bupas.feature.ordercreation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.ordercreation.domain.model.ClassificationOptionItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderLineCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerCommercialDetail
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerSearchItem
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderValidationIssue
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderValidationIssueCode
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationOutboxRepository
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationRepository
import co.com.coexito.bupas.feature.ordercreation.domain.usecase.IsQueueableOrderErrorUseCase
import co.com.coexito.bupas.feature.ordercreation.domain.usecase.ResolveOrderTypeOmUseCase
import co.com.coexito.bupas.feature.ordercreation.domain.usecase.ValidatePickupOrderWizardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CreateOrderWizardViewModel @Inject constructor(
    private val repository: OrderCreationRepository,
    private val resolveOrderTypeOmUseCase: ResolveOrderTypeOmUseCase,
    private val validateWizardUseCase: ValidatePickupOrderWizardUseCase,
    private val isQueueableOrderErrorUseCase: IsQueueableOrderErrorUseCase,
    private val outboxRepository: OrderCreationOutboxRepository?
) : ViewModel() {

    constructor(
        repository: OrderCreationRepository,
        resolveOrderTypeOmUseCase: ResolveOrderTypeOmUseCase,
        validateWizardUseCase: ValidatePickupOrderWizardUseCase
    ) : this(
        repository = repository,
        resolveOrderTypeOmUseCase = resolveOrderTypeOmUseCase,
        validateWizardUseCase = validateWizardUseCase,
        isQueueableOrderErrorUseCase = IsQueueableOrderErrorUseCase(),
        outboxRepository = null
    )

    private val _uiState = MutableStateFlow(
        CreateOrderWizardUiState(idempotencyKey = UUID.randomUUID().toString())
    )
    val uiState: StateFlow<CreateOrderWizardUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lastSubmittedSignature: String? = null
    private var lastExecutedCustomerQuery: String? = null

    init {
        loadInitialContext()
    }

    fun onEvent(event: CreateOrderWizardUiEvent) {
        when (event) {
            is CreateOrderWizardUiEvent.OnCustomerQueryChanged -> handleCustomerSearch(event.query)
            is CreateOrderWizardUiEvent.OnCustomerSelected -> handleCustomerSelected(event.customer)
            CreateOrderWizardUiEvent.OnOpenCustomerDetail -> openCustomerDetail()
            is CreateOrderWizardUiEvent.OnClassificationSelected ->
                _uiState.update { it.copy(selectedClassification = event.option) }
            is CreateOrderWizardUiEvent.OnAlternateEmailChanged ->
                _uiState.update {
                    it.copy(
                        alternateEmail = event.email.take(MAX_EMAIL_LENGTH),
                        alternateEmailEditedManually = true,
                        emailValidationError = null
                    )
                }
            CreateOrderWizardUiEvent.OnOpenAddressSelection ->
                _uiState.update { it.copy(step = CreateOrderWizardStep.ADDRESS_SELECTION) }
            is CreateOrderWizardUiEvent.OnAddressSelected -> handleAddressSelected(event.addressKey)
            CreateOrderWizardUiEvent.OnContinueFromAddresses -> loadArticlesAndAdvance()
            is CreateOrderWizardUiEvent.OnDevolutionTypeSelected ->
                _uiState.update { it.copy(selectedDevolutionType = event.devolutionType) }
            is CreateOrderWizardUiEvent.OnArticleQueryChanged ->
                _uiState.update { it.copy(articleQuery = event.query) }
            is CreateOrderWizardUiEvent.OnQuantityChanged -> handleQuantityChanged(event.referenceId, event.quantity)
            CreateOrderWizardUiEvent.OnContinueFromArticles -> validateAndGoToPickupValidation()
            CreateOrderWizardUiEvent.OnConfirmValidationSuccess ->
                _uiState.update { state ->
                    val updatedKey = ensureFreshKeyIfPayloadChanged(state)
                    state.copy(step = CreateOrderWizardStep.CONFIRMATION, idempotencyKey = updatedKey)
                }
            CreateOrderWizardUiEvent.OnCorrectFromValidation ->
                _uiState.update { it.copy(step = CreateOrderWizardStep.CUSTOMER_DETAIL) }
            is CreateOrderWizardUiEvent.OnObservationsChanged ->
                _uiState.update { it.copy(observations = event.observations.take(MAX_OBSERVATIONS_LENGTH)) }
            is CreateOrderWizardUiEvent.OnConfirmationChanged ->
                _uiState.update { it.copy(confirmed = event.confirmed) }
            CreateOrderWizardUiEvent.OnSubmitOrder -> submitOrder()
            CreateOrderWizardUiEvent.OnRetryFromValidationErrors -> handleRetryFromValidationErrors()
            CreateOrderWizardUiEvent.OnBackStep -> handleBackStep()
            CreateOrderWizardUiEvent.OnCreateAnotherOrder -> resetForAnotherOrder()
            CreateOrderWizardUiEvent.OnRetryInitialLoad -> loadInitialContext()
            CreateOrderWizardUiEvent.OnDismissNetworkError ->
                _uiState.update { it.copy(networkErrorMessage = null) }
        }
    }

    private fun loadInitialContext() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInitial = true, networkErrorMessage = null) }
            val sessionDeferred = async { repository.getSessionContext() }
            val cedisDeferred = async { repository.getCedis() }
            val orderTypesDeferred = async { repository.getOrderTypesOm() }

            val sessionResult = sessionDeferred.await()
            val cedisResult = cedisDeferred.await()
            val orderTypesResult = orderTypesDeferred.await()

            val session = sessionResult.getOrNull()
            val cedis = cedisResult.getOrElse { emptyList() }
            val orderTypes = orderTypesResult.getOrElse { emptyList() }

            val failure = sessionResult.exceptionOrNull() ?: cedisResult.exceptionOrNull() ?: orderTypesResult.exceptionOrNull()
            if (session == null && failure != null) {
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        networkErrorMessage = failure.message ?: "No fue posible cargar el contexto inicial."
                    )
                }
                return@launch
            }

            val resolvedActiveCedi = resolveSessionCedi(session, cedis)

            _uiState.update {
                it.copy(
                    isLoadingInitial = false,
                    sessionContext = session,
                    cedis = cedis,
                    activeCedi = resolvedActiveCedi,
                    orderTypesOm = orderTypes,
                    customers = emptyList(),
                    selectedCustomer = null
                )
            }
        }
    }

    private fun handleCustomerSearch(query: String) {
        if (query == _uiState.value.customerQuery) return
        val trimmed = query.trim()
        searchJob?.cancel()

        if (trimmed.length <= MIN_CUSTOMER_SEARCH_EXCLUDED_LENGTH) {
            lastExecutedCustomerQuery = null
            _uiState.update {
                it.copy(
                    customerQuery = query,
                    isSearchingCustomers = false,
                    customers = emptyList(),
                    selectedCustomer = null
                )
            }
            return
        }

        _uiState.update { it.copy(customerQuery = query) }
        if (trimmed == lastExecutedCustomerQuery) return

        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            val currentTrimmed = _uiState.value.customerQuery.trim()
            if (currentTrimmed.length <= MIN_CUSTOMER_SEARCH_EXCLUDED_LENGTH ||
                currentTrimmed == lastExecutedCustomerQuery
            ) {
                return@launch
            }
            lastExecutedCustomerQuery = currentTrimmed
            _uiState.update { it.copy(isSearchingCustomers = true, networkErrorMessage = null) }
            val sellerId = _uiState.value.sessionContext?.sellerId
            repository.searchCustomers(filter = currentTrimmed, sellerId = sellerId)
                .onSuccess { results ->
                    _uiState.update { state ->
                        val keptSelection = results.firstOrNull { it.clientId == state.selectedCustomer?.clientId }
                            ?: results.firstOrNull()
                        state.copy(
                            isSearchingCustomers = false,
                            customers = results,
                            selectedCustomer = keptSelection
                        )
                    }
                }
                .onFailure { error ->
                    lastExecutedCustomerQuery = null
                    _uiState.update {
                        it.copy(
                            isSearchingCustomers = false,
                            networkErrorMessage = error.message ?: "Error al buscar clientes."
                        )
                    }
                }
        }
    }

    private fun handleCustomerSelected(customer: CustomerSearchItem) {
        val isDifferentNit = !_uiState.value.selectedCustomer?.nit.equals(customer.nit, ignoreCase = true)
        _uiState.update { state ->
            if (isDifferentNit) {
                state.copy(
                    selectedCustomer = customer,
                    customerDetail = null,
                    addresses = emptyList(),
                    selectedAddressKey = null,
                    resolvedOrderTypeOm = null,
                    articles = emptyList(),
                    quantities = emptyMap(),
                    alternateEmail = "",
                    alternateEmailEditedManually = false,
                    confirmed = false
                )
            } else {
                state.copy(selectedCustomer = customer)
            }
        }
    }

    private fun openCustomerDetail() {
        val selected = _uiState.value.selectedCustomer ?: return
        val existingDetail = _uiState.value.customerDetail
        if (existingDetail != null && existingDetail.nit.equals(selected.nit, ignoreCase = true)) {
            _uiState.update { it.copy(step = CreateOrderWizardStep.CUSTOMER_DETAIL) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCustomerDetail = true, networkErrorMessage = null) }
            val detailDeferred = async { repository.getCustomerDetail(selected.nit) }
            val addressesDeferred = async { repository.getCustomerAddresses(selected.nit) }

            val detailResult = detailDeferred.await()
            val addressesResult = addressesDeferred.await()

            val detail = detailResult.getOrNull()
            if (detail == null) {
                _uiState.update {
                    it.copy(
                        isLoadingCustomerDetail = false,
                        networkErrorMessage = detailResult.exceptionOrNull()?.message
                            ?: "No fue posible consultar la ficha del cliente."
                    )
                }
                return@launch
            }

            val addresses = addressesResult.getOrElse { emptyList() }
            val firstAddress = addresses.firstOrNull()
            val currentState = _uiState.value
            val resolvedClassification = resolveInitialClassification(detail)
            val resolvedOrderType = resolveOrderTypeOmUseCase(
                address = firstAddress,
                customerDetail = detail,
                cedis = currentState.cedis,
                fallbackBranch = currentState.activeCedi,
                orderTypesOm = currentState.orderTypesOm
            )
            val initialAlternateEmail = if (currentState.alternateEmailEditedManually) {
                currentState.alternateEmail
            } else {
                firstAddress?.alternateEmail.orEmpty()
            }

            _uiState.update {
                it.copy(
                    isLoadingCustomerDetail = false,
                    step = CreateOrderWizardStep.CUSTOMER_DETAIL,
                    customerDetail = detail,
                    classificationOptions = detail.classificationOptions,
                    selectedClassification = resolvedClassification,
                    addresses = addresses,
                    selectedAddressKey = firstAddress?.addressKey,
                    activeCedi = resolvedOrderType.resolvedBranch ?: it.activeCedi,
                    resolvedOrderTypeOm = resolvedOrderType.orderTypeOm,
                    alternateEmail = initialAlternateEmail,
                    networkErrorMessage = addressesResult.exceptionOrNull()?.message
                )
            }
        }
    }

    private fun handleAddressSelected(addressKey: String) {
        _uiState.update { state ->
            val selectedAddr = state.addresses.firstOrNull { it.addressKey == addressKey }
            val resolved = resolveOrderTypeOmUseCase(
                address = selectedAddr,
                customerDetail = state.customerDetail,
                cedis = state.cedis,
                fallbackBranch = state.activeCedi,
                orderTypesOm = state.orderTypesOm
            )
            val nextAlternateEmail = if (state.alternateEmailEditedManually) {
                state.alternateEmail
            } else {
                selectedAddr?.alternateEmail?.takeIf { it.isNotBlank() } ?: state.alternateEmail
            }
            state.copy(
                selectedAddressKey = addressKey,
                activeCedi = resolved.resolvedBranch ?: state.activeCedi,
                resolvedOrderTypeOm = resolved.orderTypeOm,
                alternateEmail = nextAlternateEmail
            )
        }
    }

    private fun loadArticlesAndAdvance() {
        val state = _uiState.value
        val nit = state.customerDetail?.nit ?: state.selectedCustomer?.nit ?: return
        if (state.articles.isNotEmpty() && state.priceListDescription.isNotBlank()) {
            _uiState.update { it.copy(step = CreateOrderWizardStep.ARTICLES) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingArticles = true, networkErrorMessage = null) }
            repository.getOrderLinesConfig(nit)
                .onSuccess { config ->
                    _uiState.update { current ->
                        val resolvedDevolution = current.selectedDevolutionType
                            ?: config.defaultDevolutionType
                            ?: config.devolutionTypes.firstOrNull()
                        current.copy(
                            isLoadingArticles = false,
                            step = CreateOrderWizardStep.ARTICLES,
                            devolutionTypes = config.devolutionTypes,
                            selectedDevolutionType = resolvedDevolution,
                            devolutionTypeReadOnly = config.devolutionTypeReadOnly,
                            priceListDescription = config.priceListDescription,
                            articles = config.articles
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingArticles = false,
                            networkErrorMessage = error.message
                                ?: "No fue posible cargar los artículos del cliente."
                        )
                    }
                }
        }
    }

    private fun handleQuantityChanged(referenceId: Long, quantity: Int) {
        val sanitized = quantity.coerceAtLeast(0)
        _uiState.update { state ->
            val updated = state.quantities.toMutableMap()
            if (sanitized == 0) {
                updated.remove(referenceId)
            } else {
                updated[referenceId] = sanitized
            }
            state.copy(quantities = updated)
        }
    }

    private fun validateAndGoToPickupValidation() {
        val state = _uiState.value
        val result = validateWizardUseCase(
            selectedClassification = state.selectedClassification,
            selectedAddress = state.selectedAddress,
            primaryEmail = resolvePrimaryEmail(state),
            alternateEmail = state.alternateEmail,
            selectedDevolutionType = state.selectedDevolutionType,
            resolvedOrderTypeOm = state.resolvedOrderTypeOm,
            articles = state.articles,
            quantities = state.quantities
        )
        _uiState.update {
            if (result.isValid) {
                it.copy(
                    step = CreateOrderWizardStep.PICKUP_VALIDATION,
                    validationIssues = emptyList(),
                    emailValidationError = null
                )
            } else {
                it.copy(
                    step = CreateOrderWizardStep.VALIDATION_ERRORS,
                    validationIssues = result.issues,
                    emailValidationError = result.emailErrorMessage
                )
            }
        }
    }

    private fun submitOrder() {
        val state = _uiState.value
        val validation = validateWizardUseCase(
            selectedClassification = state.selectedClassification,
            selectedAddress = state.selectedAddress,
            primaryEmail = resolvePrimaryEmail(state),
            alternateEmail = state.alternateEmail,
            selectedDevolutionType = state.selectedDevolutionType,
            resolvedOrderTypeOm = state.resolvedOrderTypeOm,
            articles = state.articles,
            quantities = state.quantities
        )
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    step = CreateOrderWizardStep.VALIDATION_ERRORS,
                    validationIssues = validation.issues,
                    emailValidationError = validation.emailErrorMessage
                )
            }
            return
        }

        val command = buildCreateOrderCommand(state) ?: return
        val effectiveKey = ensureFreshKeyIfPayloadChanged(state, command)
        lastSubmittedSignature = buildCommandSignature(command)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingOrder = true,
                    idempotencyKey = effectiveKey,
                    networkErrorMessage = null
                )
            }
            repository.createPickupOrder(command, effectiveKey)
                .onSuccess { created ->
                    outboxRepository?.markSent(effectiveKey, created)
                    _uiState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            createdOrder = created,
                            queuedReasonMessage = null,
                            step = CreateOrderWizardStep.ORDER_CREATED
                        )
                    }
                }
                .onFailure { error ->
                    if (isQueueableOrderErrorUseCase(error)) {
                        val reason = error.message?.takeIf { it.isNotBlank() }
                            ?: "Tiempo de espera agotado o sin conexión con el servidor."
                        val nextRetryCount = state.queuedRetryCount + 1
                        val queuedItem = buildQueuedPickupOrder(
                            state = state,
                            command = command,
                            idempotencyKey = effectiveKey,
                            retryCount = nextRetryCount,
                            reason = reason
                        )
                        outboxRepository?.enqueueOrder(queuedItem)
                        _uiState.update {
                            it.copy(
                                isSubmittingOrder = false,
                                idempotencyKey = effectiveKey,
                                queuedRetryCount = nextRetryCount,
                                queuedReasonMessage = reason,
                                step = CreateOrderWizardStep.ORDER_QUEUED_OFFLINE
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSubmittingOrder = false,
                                step = CreateOrderWizardStep.VALIDATION_ERRORS,
                                validationIssues = listOf(
                                    OrderValidationIssue(
                                        code = OrderValidationIssueCode.ORDER_TYPE_OM_MISSING,
                                        title = "Error al crear la orden",
                                        description = error.message ?: "No fue posible crear la orden en el servidor."
                                    )
                                ),
                                emailValidationError = null
                            )
                        }
                    }
                }
        }
    }

    private fun handleRetryFromValidationErrors() {
        val state = _uiState.value
        val recheck = validateWizardUseCase(
            selectedClassification = state.selectedClassification,
            selectedAddress = state.selectedAddress,
            primaryEmail = resolvePrimaryEmail(state),
            alternateEmail = state.alternateEmail,
            selectedDevolutionType = state.selectedDevolutionType,
            resolvedOrderTypeOm = state.resolvedOrderTypeOm,
            articles = state.articles,
            quantities = state.quantities
        )
        if (recheck.isValid) {
            _uiState.update {
                it.copy(
                    step = CreateOrderWizardStep.CONFIRMATION,
                    validationIssues = emptyList(),
                    emailValidationError = null
                )
            }
            return
        }
        val nextStep = when {
            recheck.hasMissingClassification -> CreateOrderWizardStep.CUSTOMER_DETAIL
            recheck.issues.any {
                it.code == OrderValidationIssueCode.ADDRESS_MISSING ||
                    it.code == OrderValidationIssueCode.ADDRESS_SYNC_ERROR
            } -> CreateOrderWizardStep.ADDRESS_SELECTION
            recheck.hasMissingDevolutionType ||
                recheck.issues.any { it.code == OrderValidationIssueCode.ZERO_QUANTITY } ->
                CreateOrderWizardStep.ARTICLES
            else -> CreateOrderWizardStep.VALIDATION_ERRORS
        }
        _uiState.update {
            it.copy(
                step = nextStep,
                validationIssues = recheck.issues,
                emailValidationError = recheck.emailErrorMessage
            )
        }
    }

    private fun handleBackStep() {
        _uiState.update { state ->
            val previous = when (state.step) {
                CreateOrderWizardStep.CUSTOMER_SEARCH -> CreateOrderWizardStep.CUSTOMER_SEARCH
                CreateOrderWizardStep.CUSTOMER_DETAIL -> CreateOrderWizardStep.CUSTOMER_SEARCH
                CreateOrderWizardStep.ADDRESS_SELECTION -> CreateOrderWizardStep.CUSTOMER_DETAIL
                CreateOrderWizardStep.ARTICLES -> CreateOrderWizardStep.ADDRESS_SELECTION
                CreateOrderWizardStep.PICKUP_VALIDATION -> CreateOrderWizardStep.ARTICLES
                CreateOrderWizardStep.CONFIRMATION -> CreateOrderWizardStep.PICKUP_VALIDATION
                CreateOrderWizardStep.VALIDATION_ERRORS -> CreateOrderWizardStep.CONFIRMATION
                CreateOrderWizardStep.ORDER_CREATED -> CreateOrderWizardStep.ORDER_CREATED
                CreateOrderWizardStep.ORDER_QUEUED_OFFLINE -> CreateOrderWizardStep.CONFIRMATION
            }
            state.copy(step = previous)
        }
    }

    private fun resetForAnotherOrder() {
        lastSubmittedSignature = null
        lastExecutedCustomerQuery = null
        searchJob?.cancel()
        _uiState.update { state ->
            CreateOrderWizardUiState(
                isLoadingInitial = false,
                sessionContext = state.sessionContext,
                cedis = state.cedis,
                activeCedi = resolveSessionCedi(state.sessionContext, state.cedis),
                orderTypesOm = state.orderTypesOm,
                customers = emptyList(),
                selectedCustomer = null,
                idempotencyKey = UUID.randomUUID().toString()
            )
        }
    }

    private fun resolveSessionCedi(
        session: OrderCreationSessionContext?,
        cedis: List<CediBranch>
    ): CediBranch? {
        val branchRefs = session?.branchCodes.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        for (ref in branchRefs) {
            val refId = ref.toLongOrNull()
            if (refId != null) {
                cedis.firstOrNull { it.id == refId }?.let { return it }
            }
        }
        for (ref in branchRefs) {
            cedis.firstOrNull { it.code.equals(ref, ignoreCase = true) }?.let { return it }
        }
        return cedis.firstOrNull()
    }

    private fun resolveInitialClassification(
        detail: CustomerCommercialDetail
    ): ClassificationOptionItem? {
        val options = detail.classificationOptions
        return options.firstOrNull { it.defaultForRole }
            ?: options.firstOrNull { it.code.equals(detail.defaultClassification, ignoreCase = true) }
            ?: options.firstOrNull()
    }

    private fun resolvePrimaryEmail(state: CreateOrderWizardUiState): String {
        return state.selectedAddress?.primaryEmail?.takeIf { it.isNotBlank() }
            ?: state.customerDetail?.primaryEmail?.takeIf { it.isNotBlank() }
            ?: state.selectedCustomer?.email.orEmpty()
    }

    private fun buildCreateOrderCommand(state: CreateOrderWizardUiState): CreatePickupOrderCommand? {
        val detail = state.customerDetail ?: return null
        val address = state.selectedAddress ?: return null
        val classification = state.selectedClassification ?: return null
        val devolution = state.selectedDevolutionType ?: return null
        val orderTypeOm = state.resolvedOrderTypeOm ?: return null
        val branchId = state.activeCedi?.id ?: address.cediId ?: detail.initialCediId ?: return null
        val sellerId = state.sessionContext?.sellerId ?: detail.sellerId ?: return null

        val lines = state.articles.mapNotNull { article ->
            val qty = state.quantities[article.referenceId] ?: 0
            if (qty > 0) {
                CreatePickupOrderLineCommand(
                    referenceId = article.referenceId,
                    quantity = qty.toLong()
                )
            } else {
                null
            }
        }
        if (lines.isEmpty()) return null

        val erpId = if (address.isOracleSource) address.customerErpId else null
        val bupasId = if (!address.isOracleSource) address.bupasAddressId else null

        return CreatePickupOrderCommand(
            nit = detail.nit,
            classificationTypeId = classification.classificationTypeId,
            customerErpAddressId = erpId,
            bupasAddressId = bupasId,
            branchId = branchId,
            sellerId = sellerId,
            orderTypeOmId = orderTypeOm.orderTypeOmId,
            billingAccount = address.billingAccount.ifBlank { detail.primaryBillingAccount }.ifBlank { null },
            alternateEmail = state.alternateEmail.trim().ifBlank { null },
            devolutionTypeId = devolution.devolutionTypeId,
            observations = state.observations.trim().ifBlank { null },
            lines = lines
        )
    }

    private fun ensureFreshKeyIfPayloadChanged(
        state: CreateOrderWizardUiState,
        command: CreatePickupOrderCommand? = buildCreateOrderCommand(state)
    ): String {
        if (command == null || lastSubmittedSignature == null) {
            return state.idempotencyKey.ifBlank { UUID.randomUUID().toString() }
        }
        val currentSignature = buildCommandSignature(command)
        return if (currentSignature == lastSubmittedSignature) {
            state.idempotencyKey
        } else {
            UUID.randomUUID().toString()
        }
    }

    private fun buildCommandSignature(command: CreatePickupOrderCommand): String =
        "${command.nit}|${command.classificationTypeId}|${command.customerErpAddressId}|" +
            "${command.bupasAddressId}|${command.branchId}|${command.sellerId}|" +
            "${command.orderTypeOmId}|${command.alternateEmail}|${command.devolutionTypeId}|" +
            "${command.observations}|" +
            command.lines.joinToString(",") { "${it.referenceId}:${it.quantity}" }

    private fun buildQueuedPickupOrder(
        state: CreateOrderWizardUiState,
        command: CreatePickupOrderCommand,
        idempotencyKey: String,
        retryCount: Int,
        reason: String
    ): QueuedPickupOrder {
        val now = System.currentTimeMillis()
        val address = state.selectedAddress
        val sellerDisplay = listOfNotNull(
            state.sessionContext?.sellerCode?.takeIf { it.isNotBlank() }
                ?: state.customerDetail?.sellerCode?.takeIf { it.isNotBlank() },
            state.customerDetail?.sellerName?.takeIf { it.isNotBlank() }
                ?: state.sessionContext?.fullName?.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
        return QueuedPickupOrder(
            idempotencyKey = idempotencyKey,
            customerNit = command.nit,
            customerName = state.customerDetail?.businessName?.ifBlank { null }
                ?: state.selectedCustomer?.businessName.orEmpty(),
            addressSummary = listOfNotNull(
                address?.address?.takeIf { it.isNotBlank() },
                address?.cityName?.takeIf { it.isNotBlank() }
            ).joinToString(" · "),
            cediName = state.activeCedi?.branchName?.takeIf { it.isNotBlank() }
                ?: state.customerDetail?.initialCediName.orEmpty(),
            sellerDisplay = sellerDisplay,
            classificationCode = state.selectedClassification?.code.orEmpty(),
            devolutionDescription = state.selectedDevolutionType?.description.orEmpty(),
            orderTypeOmDescription = state.resolvedOrderTypeOm?.description.orEmpty(),
            totalUnits = state.totalUnits,
            estimatedWeightKg = state.estimatedWeightKg,
            estimatedValue = state.estimatedValue,
            command = command,
            status = QueuedOrderStatus.PENDING,
            retryCount = retryCount,
            lastErrorMessage = reason,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 350L
        const val MIN_CUSTOMER_SEARCH_EXCLUDED_LENGTH = 3
        const val MAX_EMAIL_LENGTH = 150
        const val MAX_OBSERVATIONS_LENGTH = 500
    }
}
