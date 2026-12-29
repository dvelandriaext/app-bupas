package co.com.coexito.bupas.feature.orders.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.orders.domain.model.OrderQueryCriteria
import co.com.coexito.bupas.feature.orders.domain.model.SellerOption
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.orders.domain.repository.OrderQueryRepository
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.ObserveUserSessionUseCase
import co.com.coexito.bupas.feature.orders.domain.usecase.ValidateOrderQueryDateRangeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel para el escenario de consulta de órdenes (`GET /v1/ordenes-recoleccion`)
 * orientado al rol Ejecutivo Comercial (y roles no conductores), con carga de catálogos desde
 * `/v1/territorios`, `/v1/procesos-orden/RECO/estados` y `/v1/sucursales/cedis`.
 */
@HiltViewModel
class OrderQueryViewModel private constructor(
    private val repository: OrderQueryRepository,
    private val validateDateRangeUseCase: ValidateOrderQueryDateRangeUseCase,
    private val observeUserSessionUseCase: ObserveUserSessionUseCase,
    private val todayProvider: () -> LocalDate
) : ViewModel() {

    @Inject
    constructor(
        repository: OrderQueryRepository,
        validateDateRangeUseCase: ValidateOrderQueryDateRangeUseCase,
        observeUserSessionUseCase: ObserveUserSessionUseCase
    ) : this(
        repository = repository,
        validateDateRangeUseCase = validateDateRangeUseCase,
        observeUserSessionUseCase = observeUserSessionUseCase,
        todayProvider = { LocalDate.now() }
    )

    constructor(
        repository: OrderQueryRepository,
        validateDateRangeUseCase: ValidateOrderQueryDateRangeUseCase,
        observeUserSessionUseCase: ObserveUserSessionUseCase,
        fixedToday: LocalDate
    ) : this(
        repository = repository,
        validateDateRangeUseCase = validateDateRangeUseCase,
        observeUserSessionUseCase = observeUserSessionUseCase,
        todayProvider = { fixedToday }
    )

    private val initialToday = todayProvider().toString()

    private val _uiState = MutableStateFlow(
        OrderQueryUiState(
            startDate = initialToday,
            endDate = initialToday
        )
    )
    val uiState: StateFlow<OrderQueryUiState> = _uiState.asStateFlow()

    private val _navigationEffects = MutableSharedFlow<OrderQueryNavigationEffect>()
    val navigationEffects: SharedFlow<OrderQueryNavigationEffect> = _navigationEffects.asSharedFlow()

    init {
        initializeContext()
    }

    fun onEvent(event: OrderQueryUiEvent) {
        when (event) {
            OrderQueryUiEvent.OnRetryLoadFilters -> initializeContext()
            is OrderQueryUiEvent.OnStartDateSelected -> updateDates(startDate = event.dateIso)
            is OrderQueryUiEvent.OnEndDateSelected -> updateDates(endDate = event.dateIso)
            is OrderQueryUiEvent.OnCediSelected -> handleCediSelected(event.cedi)
            is OrderQueryUiEvent.OnStatusSelected -> _uiState.update { it.copy(selectedStatus = event.status) }
            is OrderQueryUiEvent.OnTerritorySelected -> _uiState.update { it.copy(selectedTerritory = event.territory) }
            is OrderQueryUiEvent.OnSellerSelected -> handleSellerSelected(event.seller)
            is OrderQueryUiEvent.OnSellerSearchQuery -> loadSellersForSearch(event.query)
            OrderQueryUiEvent.OnSearchClick -> executeSearch(page = 0)
            OrderQueryUiEvent.OnRefreshOrders -> executeSearch(page = _uiState.value.page)
            OrderQueryUiEvent.OnPreviousPageClick -> changePage(_uiState.value.page - 1)
            OrderQueryUiEvent.OnNextPageClick -> changePage(_uiState.value.page + 1)
            is OrderQueryUiEvent.OnOrderDetailClick -> navigateToDetail(event.solicitudId)
            is OrderQueryUiEvent.OnViewActaClick -> navigateToActa(event.solicitudId)
        }
    }

    private fun initializeContext() {
        viewModelScope.launch {
            val today = todayProvider()
            val todayIso = today.toString()
            val session = observeUserSessionUseCase().firstOrNull()
            val isCommercialExecutive = isCommercialExecutiveRole(session)

            _uiState.update {
                it.copy(
                    startDate = it.startDate.ifBlank { todayIso },
                    endDate = it.endDate.ifBlank { todayIso },
                    isCediLocked = isCommercialExecutive,
                    isSellerLocked = isCommercialExecutive,
                    isLoadingFilters = true,
                    filterErrorMessage = null
                )
            }

            val cedisDeferred = async { repository.getCedis() }
            val statusesDeferred = async { repository.getRecoOrderStatuses() }
            val territoriesDeferred = async { repository.getTerritories() }

            val cedisResult = cedisDeferred.await()
            val statusesResult = statusesDeferred.await()
            val territoriesResult = territoriesDeferred.await()

            val catalogFailure = cedisResult.exceptionOrNull()
                ?: statusesResult.exceptionOrNull()
                ?: territoriesResult.exceptionOrNull()

            val cedis = cedisResult.getOrElse { emptyList() }
            val statuses = statusesResult.getOrElse { emptyList() }
            val territories = territoriesResult.getOrElse { emptyList() }

            val resolvedScope = resolveRoleScope(
                session = session,
                isCommercialExecutive = isCommercialExecutive,
                cedis = cedis
            )

            _uiState.update {
                it.copy(
                    cedis = cedis,
                    orderStatuses = statuses,
                    territories = territories,
                    selectedCedi = resolvedScope.selectedCedi,
                    selectedSeller = resolvedScope.selectedSeller,
                    sellers = resolvedScope.sellers,
                    isLoadingFilters = false,
                    filterErrorMessage = catalogFailure?.message ?: resolvedScope.errorMessage
                )
            }

            if (catalogFailure == null && resolvedScope.errorMessage == null) {
                executeSearch(page = 0)
            }
        }
    }

    private suspend fun resolveRoleScope(
        session: UserSession?,
        isCommercialExecutive: Boolean,
        cedis: List<CediBranch>
    ): ResolvedRoleScope {
        if (!isCommercialExecutive) {
            val sellers = repository.searchSellers().getOrElse { emptyList() }
            return ResolvedRoleScope(sellers = sellers)
        }

        val email = session?.email?.trim().orEmpty()
        val sellerFromEmail = if (email.isNotEmpty()) {
            repository.getSellerByEmail(email).getOrNull()
        } else {
            null
        }
        val sessionContext = if (sellerFromEmail == null) {
            repository.getSessionContext().getOrNull()
        } else {
            null
        }

        val resolvedSeller = sellerFromEmail ?: buildFallbackSeller(session, sessionContext, cedis)
        val matchedCedi = matchCedi(cedis, resolvedSeller, session, sessionContext)
        val sellersList = if (resolvedSeller != null) listOf(resolvedSeller) else emptyList()
        val scopeError = if (resolvedSeller == null) {
            "No se logró determinar el vendedor asignado al ejecutivo comercial."
        } else {
            null
        }

        return ResolvedRoleScope(
            selectedCedi = matchedCedi,
            selectedSeller = resolvedSeller,
            sellers = sellersList,
            errorMessage = scopeError
        )
    }

    private fun buildFallbackSeller(
        session: UserSession?,
        sessionContext: OrderCreationSessionContext?,
        cedis: List<CediBranch>
    ): SellerOption? {
        val sellerId = sessionContext?.sellerId ?: return null
        val matchedCedi = matchCedi(cedis, null, session, sessionContext)
        return SellerOption(
            id = sellerId,
            code = sessionContext.sellerCode.orEmpty(),
            fullName = sessionContext.fullName.ifBlank { session?.fullName.orEmpty() },
            cediId = matchedCedi?.id,
            cediCode = matchedCedi?.code.orEmpty(),
            cediName = matchedCedi?.branchName.orEmpty()
        )
    }

    private fun matchCedi(
        cedis: List<CediBranch>,
        seller: SellerOption?,
        session: UserSession?,
        sessionContext: OrderCreationSessionContext? = null
    ): CediBranch? {
        seller?.cediId?.let { cediId ->
            cedis.firstOrNull { it.id == cediId }?.let { return it }
        }
        seller?.cediCode?.takeIf { it.isNotBlank() }?.let { cediCode ->
            cedis.firstOrNull { it.code.equals(cediCode, ignoreCase = true) }?.let { return it }
        }
        val contextRefs = sessionContext?.branchCodes.orEmpty() + listOfNotNull(session?.userId)
        for (ref in contextRefs) {
            val trimmed = ref.trim()
            if (trimmed.isEmpty()) continue
            val numericId = trimmed.toLongOrNull()
            if (numericId != null) {
                cedis.firstOrNull { it.id == numericId }?.let { return it }
            }
            cedis.firstOrNull { it.code.equals(trimmed, ignoreCase = true) }?.let { return it }
        }
        val sessionCediName = session?.cedi?.trim().orEmpty()
        if (sessionCediName.isNotEmpty()) {
            cedis.firstOrNull { it.branchName.equals(sessionCediName, ignoreCase = true) }
                ?.let { return it }
        }
        return null
    }

    private fun isCommercialExecutiveRole(session: UserSession?): Boolean {
        if (session == null) return false
        return session.role == BupasUserRole.EJECUTIVO_COMERCIAL
    }

    private fun updateDates(
        startDate: String = _uiState.value.startDate,
        endDate: String = _uiState.value.endDate
    ) {
        val error = validateDateRangeUseCase(
            startDate = startDate,
            endDate = endDate,
            today = todayProvider()
        )
        _uiState.update {
            it.copy(
                startDate = startDate,
                endDate = endDate,
                dateRangeError = error
            )
        }
    }

    private fun handleCediSelected(cedi: CediBranch?) {
        if (_uiState.value.isCediLocked) return
        _uiState.update {
            it.copy(
                selectedCedi = cedi,
                selectedSeller = if (it.isSellerLocked) it.selectedSeller else null
            )
        }
        loadSellersByCedi(cedi)
    }

    private fun handleSellerSelected(seller: SellerOption?) {
        if (_uiState.value.isSellerLocked) return
        _uiState.update { it.copy(selectedSeller = seller) }
    }

    private fun loadSellersByCedi(cedi: CediBranch?) {
        if (_uiState.value.isSellerLocked) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSellers = true) }
            val result = if (cedi != null && cedi.code.isNotBlank()) {
                repository.getSellersByBranch(cedi.code)
            } else {
                repository.searchSellers()
            }
            _uiState.update {
                it.copy(
                    isLoadingSellers = false,
                    sellers = result.getOrElse { emptyList() }
                )
            }
        }
    }

    private fun loadSellersForSearch(query: String) {
        val state = _uiState.value
        if (state.isSellerLocked || state.selectedCedi != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSellers = true) }
            val result = repository.searchSellers(branchCode = null, filter = query)
            _uiState.update {
                it.copy(
                    isLoadingSellers = false,
                    sellers = result.getOrElse { emptyList() }
                )
            }
        }
    }

    private fun changePage(targetPage: Int) {
        if (targetPage < 0) return
        val totalPages = _uiState.value.totalPages
        if (totalPages > 0 && targetPage >= totalPages) return
        executeSearch(page = targetPage)
    }

    private fun executeSearch(page: Int) {
        val state = _uiState.value
        val dateError = validateDateRangeUseCase(
            startDate = state.startDate,
            endDate = state.endDate,
            today = todayProvider()
        )
        if (dateError != null) {
            _uiState.update { it.copy(dateRangeError = dateError) }
            return
        }

        val criteria = OrderQueryCriteria(
            startDate = state.startDate,
            endDate = state.endDate,
            orderStatusCode = state.selectedStatus?.code,
            branchId = state.selectedCedi?.id,
            sellerId = state.selectedSeller?.id,
            territoryId = state.selectedTerritory?.id,
            page = page,
            size = state.pageSize
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingOrders = true,
                    ordersErrorMessage = null,
                    dateRangeError = null
                )
            }
            repository.searchOrders(criteria)
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isLoadingOrders = false,
                            hasSearched = true,
                            orders = result.items,
                            page = result.page,
                            pageSize = result.size,
                            totalElements = result.totalElements,
                            totalPages = result.totalPages,
                            ordersErrorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingOrders = false,
                            hasSearched = true,
                            ordersErrorMessage = error.message
                                ?: "No fue posible consultar las órdenes de recolección."
                        )
                    }
                }
        }
    }

    private fun navigateToDetail(solicitudId: Long) {
        viewModelScope.launch {
            _navigationEffects.emit(
                OrderQueryNavigationEffect.NavigateToOrderDetail(solicitudId.toString())
            )
        }
    }

    private fun navigateToActa(solicitudId: Long) {
        viewModelScope.launch {
            _navigationEffects.emit(
                OrderQueryNavigationEffect.NavigateToActaCertificate(solicitudId.toString())
            )
        }
    }

    private data class ResolvedRoleScope(
        val selectedCedi: CediBranch? = null,
        val selectedSeller: SellerOption? = null,
        val sellers: List<SellerOption> = emptyList(),
        val errorMessage: String? = null
    )
}
