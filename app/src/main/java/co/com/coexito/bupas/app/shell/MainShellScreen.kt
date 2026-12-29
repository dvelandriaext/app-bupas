package co.com.coexito.bupas.app.shell

import co.com.coexito.bupas.feature.dashboard.presentation.HomeDashboardScreen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.BuildConfig
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.components.BupasAlertModal
import co.com.coexito.bupas.core.designsystem.components.BupasBottomNavBar
import co.com.coexito.bupas.core.designsystem.components.BupasErrorButton
import co.com.coexito.bupas.core.designsystem.components.BupasMainTab
import co.com.coexito.bupas.core.designsystem.components.BupasNavigationRail
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasStatusBadge
import co.com.coexito.bupas.core.designsystem.components.BupasThemeModeSelector
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.core.designsystem.theme.ThemeMode
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.feature.orders.domain.model.OrderQuerySummary
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.orders.presentation.OrderQueryRoute
import co.com.coexito.bupas.feature.orders.presentation.OrderQueryUiEvent
import co.com.coexito.bupas.feature.orders.presentation.OrderQueryViewModel
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxRoute
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxUiEvent
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxViewModel
import co.com.coexito.bupas.feature.sync.presentation.SyncStatusViewModel
import java.util.Locale

private val TabletBreakpointWidth = 600.dp
private val ExpandedTwoPaneWidth = 840.dp

/**
 * Shell principal adaptativo (Mockups v2):
 * - Teléfono (< 600dp): `BupasBottomNavBar`
 * - Tableta (>= 600dp): `BupasNavigationRail`
 */
@Composable
fun MainShellRoute(
    session: UserSession?,
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToFieldCollection: (String) -> Unit,
    onNavigateToActa: (String) -> Unit,
    onNavigateToSyncCenter: () -> Unit,
    onNavigateToCreateOrder: () -> Unit,
    onSafeLogout: () -> Unit,
    modifier: Modifier = Modifier,
    syncStatusViewModel: SyncStatusViewModel = hiltViewModel()
) {
    val isDriver = session?.role == BupasUserRole.CONDUCTOR
    val ordersViewModel: OrdersInboxViewModel? = if (isDriver) hiltViewModel() else null
    val orderQueryViewModel: OrderQueryViewModel? =
        if (session != null && !isDriver) hiltViewModel() else null

    val ordersState = ordersViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val orderQueryState = orderQueryViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val initialSyncState by syncStatusViewModel.syncState.collectAsStateWithLifecycle()
    val queuedOrders by syncStatusViewModel.queuedOrders.collectAsStateWithLifecycle()
    val dashboardOrders = remember(isDriver, ordersState?.orders, orderQueryState?.orders) {
        if (isDriver) {
            ordersState?.orders.orEmpty()
        } else {
            orderQueryState?.orders.orEmpty().map { it.toDashboardOrder() }
        }
    }
    val driverPendingCount = if (isDriver) ordersState?.pendingSyncCount ?: 0 else 0
    val totalPendingSyncCount = driverPendingCount +
        queuedOrders.count { it.status != QueuedOrderStatus.SENT }
    var selectedTab by rememberSaveable { mutableStateOf(BupasMainTab.HOME) }
    var selectedTabletOrderId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(session?.username) {
        if (session != null) {
            syncStatusViewModel.triggerPostLoginSyncIfNeeded(session.username)
        }
    }

    val driverSubtitle = if (session != null) {
        "${session.fullName} · ${session.cedi} (${session.role.displayName})"
    } else {
        "Rol: Conductor en Campo"
    }
    val ordersLabel = if (session == null || isDriver) {
        "Mis órdenes"
    } else {
        "Órdenes"
    }
    val onTabSelected: (BupasMainTab) -> Unit = { tab ->
        val wasAlreadyOnOrders = selectedTab == BupasMainTab.ORDERS && tab == BupasMainTab.ORDERS
        selectedTab = tab
        if (wasAlreadyOnOrders) {
            if (isDriver) {
                ordersViewModel?.onEvent(OrdersInboxUiEvent.OnRefreshOrders)
            } else {
                orderQueryViewModel?.onEvent(OrderQueryUiEvent.OnRefreshOrders)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= TabletBreakpointWidth
        val useTwoPane = maxWidth >= ExpandedTwoPaneWidth

        Scaffold(
            bottomBar = {
                if (!useNavigationRail) {
                    BupasBottomNavBar(
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        ordersLabel = ordersLabel
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    BupasNavigationRail(
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        ordersLabel = ordersLabel
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        BupasMainTab.HOME -> HomeDashboardScreen(
                            session = session,
                            orders = dashboardOrders,
                            isOfflineMode = if (isDriver) ordersState?.isOfflineMode ?: false else false,
                            pendingSyncCount = totalPendingSyncCount,
                            onOpenOrderDetail = onNavigateToDetail,
                            onNavigateToOrders = { selectedTab = BupasMainTab.ORDERS },
                            onNavigateToActas = { selectedTab = BupasMainTab.ACTAS },
                            onSyncClick = onNavigateToSyncCenter,
                            onCreateOrderClick = onNavigateToCreateOrder,
                            initialSyncState = initialSyncState
                        )
                        BupasMainTab.ORDERS -> if (isDriver && ordersViewModel != null) {
                            if (useTwoPane) {
                                val selectedOrder = dashboardOrders.firstOrNull {
                                    it.numeroSolicitud == selectedTabletOrderId
                                } ?: dashboardOrders.firstOrNull()
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(0.42f)) {
                                        OrdersInboxRoute(
                                            driverSubtitle = driverSubtitle,
                                            themeMode = themeMode,
                                            onThemeModeSelected = onThemeModeSelected,
                                            onNavigateToDetail = { selectedTabletOrderId = it },
                                            onNavigateToActa = onNavigateToActa,
                                            onSafeLogout = onSafeLogout,
                                            viewModel = ordersViewModel
                                        )
                                    }
                                    TabletOrderPreviewPane(
                                        order = selectedOrder,
                                        isDriver = true,
                                        onOpenFullDetail = onNavigateToDetail,
                                        onStartCollection = onNavigateToFieldCollection,
                                        onOpenActa = onNavigateToActa,
                                        modifier = Modifier.weight(0.58f)
                                    )
                                }
                            } else {
                                OrdersInboxRoute(
                                    driverSubtitle = driverSubtitle,
                                    themeMode = themeMode,
                                    onThemeModeSelected = onThemeModeSelected,
                                    onNavigateToDetail = onNavigateToDetail,
                                    onNavigateToActa = onNavigateToActa,
                                    onSafeLogout = onSafeLogout,
                                    viewModel = ordersViewModel
                                )
                            }
                        } else if (orderQueryViewModel != null) {
                            if (useTwoPane) {
                                val selectedSummary = orderQueryState?.orders.orEmpty().firstOrNull {
                                    it.numeroSolicitud == selectedTabletOrderId
                                } ?: orderQueryState?.orders.orEmpty().firstOrNull()
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(0.42f)) {
                                        OrderQueryRoute(
                                            userSubtitle = driverSubtitle,
                                            themeMode = themeMode,
                                            onThemeModeSelected = onThemeModeSelected,
                                            onNavigateToDetail = { selectedTabletOrderId = it },
                                            onNavigateToActa = onNavigateToActa,
                                            onSafeLogout = onSafeLogout,
                                            viewModel = orderQueryViewModel
                                        )
                                    }
                                    TabletOrderQueryPreviewPane(
                                        summary = selectedSummary,
                                        onOpenFullDetail = onNavigateToDetail,
                                        onOpenActa = onNavigateToActa,
                                        modifier = Modifier.weight(0.58f)
                                    )
                                }
                            } else {
                                OrderQueryRoute(
                                    userSubtitle = driverSubtitle,
                                    themeMode = themeMode,
                                    onThemeModeSelected = onThemeModeSelected,
                                    onNavigateToDetail = onNavigateToDetail,
                                    onNavigateToActa = onNavigateToActa,
                                    onSafeLogout = onSafeLogout,
                                    viewModel = orderQueryViewModel
                                )
                            }
                        }
                        BupasMainTab.ACTAS -> ActasTabScreen(
                            orders = dashboardOrders,
                            driverName = session?.fullName ?: "Usuario",
                            onOpenActa = onNavigateToActa
                        )
                        BupasMainTab.PROFILE -> ProfileTabScreen(
                            session = session,
                            themeMode = themeMode,
                            onThemeModeSelected = onThemeModeSelected,
                            onSafeLogout = onSafeLogout
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletOrderPreviewPane(
    order: OrdenRecoleccion?,
    isDriver: Boolean,
    onOpenFullDetail: (String) -> Unit,
    onStartCollection: (String) -> Unit,
    onOpenActa: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (order == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Selecciona una orden para ver el detalle",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BupasStatusBadge(status = order.estado)
                        Text(
                            text = "OM ${order.identificadorOm}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = order.razonSocialCliente,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "NIT ${order.nitCliente} · ${order.direccionRecogida} · ${order.ciudad}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ARTÍCULOS (${order.articulos.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    order.articulos.forEach { art ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = art.descripcion, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${art.cantidadActa ?: art.cantidadInicial} unid",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isDriver) {
                    BupasPrimaryButton(
                        text = "Registrar recolección",
                        onClick = { onStartCollection(order.numeroSolicitud) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!order.numeroActaGenerada.isNullOrBlank()) {
                    BupasPrimaryButton(
                        text = "Ver Acta",
                        onClick = { onOpenActa(order.numeroSolicitud) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    BupasPrimaryButton(
                        text = "Detalle completo",
                        onClick = { onOpenFullDetail(order.numeroSolicitud) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabletOrderQueryPreviewPane(
    summary: OrderQuerySummary?,
    onOpenFullDetail: (String) -> Unit,
    onOpenActa: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (summary == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Selecciona una orden para ver el resumen",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Solicitud ${summary.solicitudId} · OM ${summary.recollectionOm.ifBlank { "-" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = summary.customerName.ifBlank { "-" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "NIT ${summary.customerNit} · ${summary.pickupAddress} · ${summary.city}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Estado: ${summary.orderStatusDescription.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BupasPrimaryButton(
                    text = "Detalle completo",
                    onClick = { onOpenFullDetail(summary.numeroSolicitud) },
                    modifier = Modifier.weight(1f)
                )
                if (!summary.actaNumber.isNullOrBlank()) {
                    BupasPrimaryButton(
                        text = "Ver Acta",
                        onClick = { onOpenActa(summary.numeroSolicitud) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActasTabScreen(
    orders: List<OrdenRecoleccion>,
    driverName: String,
    onOpenActa: (String) -> Unit
) {
    val ordersWithActa = orders.filter { !it.numeroActaGenerada.isNullOrBlank() }
    var onlyPending by rememberSaveable { mutableStateOf(false) }
    val filtered = if (onlyPending) ordersWithActa.filter { it.isPendingSync } else ordersWithActa

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Actas",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = driverName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                BupasTheme.extendedColors.primaryGradientStart,
                                BupasTheme.extendedColors.primaryGradientEnd
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Actas de mis órdenes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "${ordersWithActa.size}",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyPending,
                    onClick = { onlyPending = false },
                    label = { Text("Todas (${ordersWithActa.size})") }
                )
                FilterChip(
                    selected = onlyPending,
                    onClick = { onlyPending = true },
                    label = { Text("Pendientes envío") }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                ) {
                    Text(
                        text = "Aún no hay actas disponibles con el filtro actual.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.numeroSolicitud }) { order ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onOpenActa(order.numeroSolicitud) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = order.numeroActaGenerada ?: "",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${order.razonSocialCliente} · #${order.numeroSolicitud}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", order.pesoTotalEstimadoKg)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Ver PDF",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTabScreen(
    session: UserSession?,
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onSafeLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Perfil",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = session?.fullName ?: "Usuario BUPAS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = session?.role?.displayName ?: "Conductor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                ProfileDetailRow(label = "Usuario", value = session?.username ?: "-")
                ProfileDetailRow(label = "Correo", value = session?.email ?: "-")
                ProfileDetailRow(label = "CEDI", value = session?.cedi ?: "-")
                ProfileDetailRow(
                    label = "Entorno",
                    value = AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT).badgeLabel ?: BuildConfig.ENVIRONMENT
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Apariencia",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                BupasThemeModeSelector(
                    selectedMode = themeMode,
                    onModeSelected = onThemeModeSelected
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        BupasErrorButton(
            text = "Cerrar sesión",
            onClick = onSafeLogout,
            leadingIcon = Icons.AutoMirrored.Filled.Logout
        )
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
