package co.com.coexito.bupas.feature.orders.presentation

import androidx.compose.runtime.Immutable
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.orders.domain.model.OrderQuerySummary
import co.com.coexito.bupas.feature.orders.domain.model.OrderStatusOption
import co.com.coexito.bupas.feature.orders.domain.model.SellerOption
import co.com.coexito.bupas.feature.orders.domain.model.TerritoryOption

@Immutable
data class OrderQueryUiState(
    val startDate: String = "",
    val endDate: String = "",
    val dateRangeError: String? = null,
    val cedis: List<CediBranch> = emptyList(),
    val selectedCedi: CediBranch? = null,
    val isCediLocked: Boolean = false,
    val orderStatuses: List<OrderStatusOption> = emptyList(),
    val selectedStatus: OrderStatusOption? = null,
    val territories: List<TerritoryOption> = emptyList(),
    val selectedTerritory: TerritoryOption? = null,
    val sellers: List<SellerOption> = emptyList(),
    val selectedSeller: SellerOption? = null,
    val isSellerLocked: Boolean = false,
    val isLoadingFilters: Boolean = true,
    val isLoadingSellers: Boolean = false,
    val isLoadingOrders: Boolean = false,
    val filterErrorMessage: String? = null,
    val ordersErrorMessage: String? = null,
    val hasSearched: Boolean = false,
    val orders: List<OrderQuerySummary> = emptyList(),
    val page: Int = 0,
    val pageSize: Int = 20,
    val totalElements: Long = 0L,
    val totalPages: Int = 0
) {
    val canSubmitQuery: Boolean
        get() = !isLoadingFilters && !isLoadingOrders && dateRangeError == null
}

sealed interface OrderQueryUiEvent {
    data object OnRetryLoadFilters : OrderQueryUiEvent
    data class OnStartDateSelected(val dateIso: String) : OrderQueryUiEvent
    data class OnEndDateSelected(val dateIso: String) : OrderQueryUiEvent
    data class OnCediSelected(val cedi: CediBranch?) : OrderQueryUiEvent
    data class OnStatusSelected(val status: OrderStatusOption?) : OrderQueryUiEvent
    data class OnTerritorySelected(val territory: TerritoryOption?) : OrderQueryUiEvent
    data class OnSellerSelected(val seller: SellerOption?) : OrderQueryUiEvent
    data class OnSellerSearchQuery(val query: String) : OrderQueryUiEvent
    data object OnSearchClick : OrderQueryUiEvent
    data object OnRefreshOrders : OrderQueryUiEvent
    data object OnPreviousPageClick : OrderQueryUiEvent
    data object OnNextPageClick : OrderQueryUiEvent
    data class OnOrderDetailClick(val solicitudId: Long) : OrderQueryUiEvent
    data class OnViewActaClick(val solicitudId: Long) : OrderQueryUiEvent
}

sealed interface OrderQueryNavigationEffect {
    data class NavigateToOrderDetail(val numeroSolicitud: String) : OrderQueryNavigationEffect
    data class NavigateToActaCertificate(val numeroSolicitud: String) : OrderQueryNavigationEffect
}
