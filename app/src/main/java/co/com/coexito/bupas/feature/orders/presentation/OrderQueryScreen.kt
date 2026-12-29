package co.com.coexito.bupas.feature.orders.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.BuildConfig
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextButton
import co.com.coexito.bupas.core.designsystem.components.BupasThemeSettingsDialog
import co.com.coexito.bupas.core.designsystem.components.BupasTopBar
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.core.designsystem.theme.ThemeMode

/**
 * Pantalla de Consulta de Órdenes (`GET /v1/ordenes-recoleccion`) para Ejecutivo Comercial
 * y roles administrativos/comerciales. No invoca la bandeja exclusiva de conductores (`/asignadas`).
 */
@Composable
fun OrderQueryRoute(
    userSubtitle: String,
    onNavigateToDetail: (String) -> Unit,
    onSafeLogout: () -> Unit,
    onNavigateToActa: (String) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    viewModel: OrderQueryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.navigationEffects.collect { effect ->
            when (effect) {
                is OrderQueryNavigationEffect.NavigateToOrderDetail ->
                    onNavigateToDetail(effect.numeroSolicitud)
                is OrderQueryNavigationEffect.NavigateToActaCertificate ->
                    onNavigateToActa(effect.numeroSolicitud)
            }
        }
    }

    OrderQueryScreen(
        uiState = uiState,
        userSubtitle = userSubtitle,
        onEvent = viewModel::onEvent,
        onThemeSettingsClick = { showThemeDialog = true },
        onSafeLogout = onSafeLogout
    )

    if (showThemeDialog) {
        BupasThemeSettingsDialog(
            selectedMode = themeMode,
            onModeSelected = onThemeModeSelected,
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
fun OrderQueryScreen(
    uiState: OrderQueryUiState,
    userSubtitle: String,
    onEvent: (OrderQueryUiEvent) -> Unit,
    onSafeLogout: () -> Unit,
    modifier: Modifier = Modifier,
    onThemeSettingsClick: (() -> Unit)? = null
) {
    var filtersExpanded by rememberSaveable { mutableStateOf(true) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BupasTopBar(
                title = "Consultar Órdenes",
                subtitle = userSubtitle,
                environmentLabel = AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT).badgeLabel,
                onRefreshClick = { onEvent(OrderQueryUiEvent.OnRefreshOrders) },
                onThemeSettingsClick = onThemeSettingsClick,
                onLogoutClick = onSafeLogout
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(BupasTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.md)
        ) {
            item {
                OrderQueryFiltersCard(
                    uiState = uiState,
                    expanded = filtersExpanded,
                    onToggleExpanded = { filtersExpanded = !filtersExpanded },
                    onEvent = onEvent
                )
            }

            if (uiState.isLoadingFilters) {
                item {
                    OrderQueryCenteredLoader(message = "Cargando criterios de consulta…")
                }
            } else if (uiState.filterErrorMessage != null) {
                item {
                    OrderQueryErrorBox(
                        message = uiState.filterErrorMessage,
                        onRetry = { onEvent(OrderQueryUiEvent.OnRetryLoadFilters) }
                    )
                }
            } else if (uiState.isLoadingOrders) {
                item {
                    OrderQueryCenteredLoader(message = "Consultando órdenes de recolección…")
                }
            } else if (uiState.ordersErrorMessage != null) {
                item {
                    OrderQueryErrorBox(
                        message = uiState.ordersErrorMessage,
                        onRetry = { onEvent(OrderQueryUiEvent.OnRefreshOrders) }
                    )
                }
            } else if (uiState.orders.isEmpty()) {
                item {
                    OrderQueryEmptyBox(hasSearched = uiState.hasSearched)
                }
            } else {
                item {
                    OrderQueryResultsSummaryBar(
                        visibleCount = uiState.orders.size,
                        totalElements = uiState.totalElements,
                        page = uiState.page,
                        totalPages = uiState.totalPages
                    )
                }

                items(
                    items = uiState.orders,
                    key = { it.solicitudId }
                ) { order ->
                    OrderQuerySummaryCard(
                        order = order,
                        onViewDetailClick = { onEvent(OrderQueryUiEvent.OnOrderDetailClick(it)) },
                        onViewActaClick = if (!order.actaNumber.isNullOrBlank()) {
                            { onEvent(OrderQueryUiEvent.OnViewActaClick(it)) }
                        } else {
                            null
                        }
                    )
                }

                if (uiState.totalPages > 1) {
                    item {
                        OrderQueryPaginationBar(
                            page = uiState.page,
                            totalPages = uiState.totalPages,
                            onPreviousClick = { onEvent(OrderQueryUiEvent.OnPreviousPageClick) },
                            onNextClick = { onEvent(OrderQueryUiEvent.OnNextPageClick) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderQueryResultsSummaryBar(
    visibleCount: Int,
    totalElements: Long,
    page: Int,
    totalPages: Int
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BupasTheme.spacing.md, vertical = BupasTheme.spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mostrando $visibleCount de $totalElements órdenes",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (totalPages > 0) {
                Text(
                    text = "Pág. ${page + 1} / $totalPages",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OrderQueryPaginationBar(
    page: Int,
    totalPages: Int,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BupasTextButton(
            text = "Anterior",
            enabled = page > 0,
            onClick = onPreviousClick
        )
        Text(
            text = "Página ${page + 1} de $totalPages",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BupasTextButton(
            text = "Siguiente",
            enabled = page + 1 < totalPages,
            onClick = onNextClick
        )
    }
}

@Composable
private fun OrderQueryCenteredLoader(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BupasTheme.spacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
        ) {
            CircularProgressIndicator()
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OrderQueryErrorBox(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BupasTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.md)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        BupasPrimaryButton(text = "Reintentar", onClick = onRetry)
    }
}

@Composable
private fun OrderQueryEmptyBox(hasSearched: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BupasTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
    ) {
        Icon(
            imageVector = Icons.Default.Inbox,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (hasSearched) {
                "No se han encontrado resultados según los criterios indicados."
            } else {
                "Seleccione los filtros requeridos y presione Consultar para visualizar las órdenes."
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderQueryScreenPreview() {
    BupasTheme {
        OrderQueryScreen(
            uiState = OrderQueryUiState(
                startDate = "2026-12-28",
                endDate = "2026-12-28",
                isCediLocked = true,
                isSellerLocked = true,
                isLoadingFilters = false,
                hasSearched = true
            ),
            userSubtitle = "Dixon Enrique · CEDI BQUILLA (Ejecutivo Comercial)",
            onEvent = {},
            onSafeLogout = {}
        )
    }
}
