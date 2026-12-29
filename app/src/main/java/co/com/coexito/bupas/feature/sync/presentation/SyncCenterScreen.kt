package co.com.coexito.bupas.feature.sync.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.BuildConfig
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasTopBar
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import co.com.coexito.bupas.feature.sync.domain.model.ResourceSyncProgress
import co.com.coexito.bupas.feature.sync.domain.model.SyncResourceStatus
import java.util.Locale

/**
 * Centro de Sincronización Outbox e Inicial (SPEC-007 · Láminas 41–45).
 */
@Composable
fun SyncCenterScreen(
    orders: List<OrdenRecoleccion>,
    isOfflineMode: Boolean,
    isSyncing: Boolean,
    onSyncNowClick: () -> Unit,
    onOpenOrderDetail: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    initialSyncState: InitialSyncState = InitialSyncState(),
    queuedOrders: List<QueuedPickupOrder> = emptyList(),
    queuedSyncFeedback: String? = null,
    onRefreshCatalogsClick: () -> Unit = {},
    onRetryResourceClick: (String) -> Unit = {},
    onResendQueuedOrderClick: (String) -> Unit = {},
    onDeleteQueuedOrderClick: (String) -> Unit = {},
    onDismissQueuedFeedbackClick: () -> Unit = {}
) {
    val pendingOrders = orders.filter { it.isPendingSync }
    val syncedOrders = orders.filterNot { it.isPendingSync }
    val pendingQueuedOrders = queuedOrders.filter { it.status != QueuedOrderStatus.SENT }
    val errorQueuedCount = queuedOrders.count { it.status == QueuedOrderStatus.ERROR }
    val sentQueuedOrders = queuedOrders.filter { it.status == QueuedOrderStatus.SENT }
    val totalPendingCount = pendingOrders.size + pendingQueuedOrders.size
    val totalSentCount = syncedOrders.size + sentQueuedOrders.size
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var wifiOnly by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BupasTopBar(
                title = "Sincronización",
                subtitle = "Centro Outbox · Cola de escritura",
                environmentLabel = AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT).badgeLabel,
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    BupasPrimaryButton(
                        text = if (isSyncing) "Sincronizando..." else "Sincronizar ahora",
                        leadingIcon = Icons.Default.Sync,
                        isLoading = isSyncing,
                        enabled = !isOfflineMode && totalPendingCount > 0,
                        onClick = onSyncNowClick
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOfflineMode) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = if (isOfflineMode) BupasTheme.extendedColors.warningContent else BupasTheme.extendedColors.successAccent
                                )
                                Column {
                                    Text(
                                        text = if (isOfflineMode) "Sin conexión" else "En línea",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (isOfflineMode) "Operando con cola local" else "Sincronización activa",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = if (isOfflineMode) BupasTheme.extendedColors.warningContainer else BupasTheme.extendedColors.infoContainer,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (isOfflineMode) "• Offline" else "• Al día",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isOfflineMode) BupasTheme.extendedColors.warningContent else BupasTheme.extendedColors.successAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SyncKpi(value = "$totalPendingCount", label = "En cola")
                            SyncKpi(value = "$errorQueuedCount", label = "Con error")
                            SyncKpi(value = "$totalSentCount", label = "Sincronizadas")
                        }
                    }
                }
            }

            if (!queuedSyncFeedback.isNullOrBlank()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = BupasTheme.extendedColors.infoContainer,
                        border = BorderStroke(1.dp, BupasTheme.extendedColors.infoContent.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = queuedSyncFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = BupasTheme.extendedColors.infoContent,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissQueuedFeedbackClick) {
                                Text("Ok")
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Pendientes · $totalPendingCount") }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Enviados · $totalSentCount") }
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("Evidencias y conflictos") }
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sincronizar solo con WiFi",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Switch(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
                    }
                }
            }

            if (selectedTab == 2) {
                item {
                    SyncDiagnosticsAndConflictsCard(
                        initialSyncState = initialSyncState,
                        isOfflineMode = isOfflineMode,
                        onRefreshCatalogsClick = onRefreshCatalogsClick,
                        onRetryResourceClick = onRetryResourceClick
                    )
                }
            } else {
                val visibleOrders = if (selectedTab == 0) pendingOrders else syncedOrders
                val visibleQueued = if (selectedTab == 0) pendingQueuedOrders else sentQueuedOrders
                if (visibleOrders.isEmpty() && visibleQueued.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                        ) {
                            Text(
                                text = if (selectedTab == 0) "No hay operaciones pendientes en cola." else "No hay envíos recientes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(visibleQueued, key = { "queued_${it.idempotencyKey}" }) { queued ->
                        QueuedPickupOrderCard(
                            order = queued,
                            isOfflineMode = isOfflineMode,
                            isSyncing = isSyncing,
                            onResendClick = { onResendQueuedOrderClick(queued.idempotencyKey) },
                            onDeleteClick = { onDeleteQueuedOrderClick(queued.idempotencyKey) }
                        )
                    }
                    items(visibleOrders, key = { it.numeroSolicitud }) { order ->
                        Card(
                            onClick = { onOpenOrderDetail(order.numeroSolicitud) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Orden #${order.numeroSolicitud}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = order.razonSocialCliente,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (order.isPendingSync) BupasTheme.extendedColors.warningContainer else BupasTheme.extendedColors.infoContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = if (order.isPendingSync) "En cola" else "Enviado",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (order.isPendingSync) BupasTheme.extendedColors.warningContent else BupasTheme.extendedColors.successAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncDiagnosticsAndConflictsCard(
    initialSyncState: InitialSyncState,
    isOfflineMode: Boolean,
    onRefreshCatalogsClick: () -> Unit,
    onRetryResourceClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Descarga inicial offline",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${(initialSyncState.overallProgress * 100).toInt()} %",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { initialSyncState.overallProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (initialSyncState.hasPartialErrors) {
                        BupasTheme.extendedColors.warningContent
                    } else {
                        BupasTheme.extendedColors.successAccent
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = when {
                        initialSyncState.isRunning ->
                            "Descargando ${initialSyncState.currentResourceName ?: "recursos"}..."
                        initialSyncState.errorMessage != null ->
                            initialSyncState.errorMessage
                        initialSyncState.isReadyOffline ->
                            "Catálogos y datos locales sincronizados y listos para uso offline."
                        else ->
                            "Sin descarga inicial registrada en esta sesión."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BupasSecondaryButton(
                    text = if (initialSyncState.isRunning) "Sincronizando catálogos..." else "Actualizar catálogos offline",
                    enabled = !isOfflineMode && !initialSyncState.isRunning,
                    onClick = onRefreshCatalogsClick
                )
            }
        }

        if (initialSyncState.resources.isNotEmpty()) {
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
                    Text(
                        text = "Recursos sincronizados (${initialSyncState.resources.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    initialSyncState.resources.forEach { resource ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        ResourceSyncStatusRow(
                            resource = resource,
                            isOfflineMode = isOfflineMode,
                            onRetryClick = { onRetryResourceClick(resource.resourceName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceSyncStatusRow(
    resource: ResourceSyncProgress,
    isOfflineMode: Boolean,
    onRetryClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = resource.resourceName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = "${resource.syncedItems} reg · pág ${resource.currentPage}/${resource.totalPages}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (resource.errorMessage != null) {
                Text(
                    text = resource.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        val (badgeText, badgeContainer, badgeContent) = when (resource.status) {
            SyncResourceStatus.COMPLETED -> Triple(
                "Al día",
                BupasTheme.extendedColors.infoContainer,
                BupasTheme.extendedColors.successAccent
            )
            SyncResourceStatus.IN_PROGRESS -> Triple(
                "Descargando",
                BupasTheme.extendedColors.warningContainer,
                BupasTheme.extendedColors.warningContent
            )
            SyncResourceStatus.FAILED -> Triple(
                "Reintentar",
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.error
            )
            SyncResourceStatus.IDLE -> Triple(
                "En espera",
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            color = badgeContainer,
            shape = CircleShape,
            onClick = {
                if (resource.status == SyncResourceStatus.FAILED && !isOfflineMode) {
                    onRetryClick()
                }
            }
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = badgeContent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun QueuedPickupOrderCard(
    order: QueuedPickupOrder,
    isOfflineMode: Boolean,
    isSyncing: Boolean,
    onResendClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val weightFmt = String.format(Locale.forLanguageTag("es-CO"), "%.1f kg", order.estimatedWeightKg)
    val isSent = order.status == QueuedOrderStatus.SENT
    val isError = order.status == QueuedOrderStatus.ERROR
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else BupasTheme.extendedColors.borderDisabled
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nueva orden · ${order.customerName.ifBlank { order.customerNit }}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "NIT ${order.customerNit} · ${order.totalUnits} unid · $weightFmt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = when {
                        isSent -> BupasTheme.extendedColors.infoContainer
                        isError -> MaterialTheme.colorScheme.errorContainer
                        else -> BupasTheme.extendedColors.warningContainer
                    },
                    shape = CircleShape
                ) {
                    Text(
                        text = when {
                            isSent -> "Enviada #${order.createdOrderId ?: ""}"
                            isError -> "Error · ${order.retryCount} int."
                            else -> "En cola"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = when {
                            isSent -> BupasTheme.extendedColors.successAccent
                            isError -> MaterialTheme.colorScheme.error
                            else -> BupasTheme.extendedColors.warningContent
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (order.addressSummary.isNotBlank()) {
                Text(
                    text = order.addressSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Idempotency-Key: ${order.idempotencyKey}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            if (!order.lastErrorMessage.isNullOrBlank() && !isSent) {
                Text(
                    text = order.lastErrorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (!isSent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BupasSecondaryButton(
                        text = "Reenviar",
                        enabled = !isOfflineMode && !isSyncing,
                        onClick = onResendClick,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDeleteClick) {
                        Text("Descartar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncKpi(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
