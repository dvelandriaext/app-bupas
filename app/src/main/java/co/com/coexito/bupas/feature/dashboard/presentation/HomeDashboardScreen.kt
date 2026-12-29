package co.com.coexito.bupas.feature.dashboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasOfflineBanner
import co.com.coexito.bupas.core.designsystem.components.BupasStatusBadge
import co.com.coexito.bupas.core.designsystem.components.CoeBrandMark
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.domain.shared.OrdenStatus
import co.com.coexito.bupas.domain.shared.UserSession

/**
 * Dashboard principal `Inicio` (Láminas 07 y 08 · SPEC-002), adaptado por rol:
 * - Conductor: KPIs operativos, estado offline, Próxima parada y Cola de sincronización.
 * - Ejecutivo / Comercial / Admin: Accesos rápidos (Crear orden, Consultar, Actas, Sync) y resumen del día.
 */
@Composable
fun HomeDashboardScreen(
    session: UserSession?,
    orders: List<OrdenRecoleccion>,
    isOfflineMode: Boolean,
    pendingSyncCount: Int,
    onOpenOrderDetail: (String) -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToActas: () -> Unit,
    onSyncClick: () -> Unit,
    onCreateOrderClick: () -> Unit,
    modifier: Modifier = Modifier,
    initialSyncState: InitialSyncState = InitialSyncState()
) {
    val isDriver = session == null || session.role == BupasUserRole.CONDUCTOR
    val firstName = session?.fullName?.trim()?.substringBefore(" ")?.ifBlank { "Usuario" } ?: "Conductor"
    val initials = session?.fullName
        ?.split(" ")
        ?.filter { it.isNotBlank() }
        ?.take(2)
        ?.joinToString("") { it.first().uppercaseChar().toString() }
        ?: "CO"

    val assignedCount = orders.count { it.estado == OrdenStatus.ORDEN_ASIGNADA }
    val inAttentionCount = orders.count {
        it.estado == OrdenStatus.EN_ATENCION || it.estado == OrdenStatus.RECOLECCION_PARCIAL
    }
    val completedCount = orders.count { it.estado == OrdenStatus.RECOLECCION_REALIZADA }
    val notCollectedCount = orders.count { it.estado == OrdenStatus.NO_RECOLECTADA }
    val nextStopOrder = orders.firstOrNull {
        it.estado == OrdenStatus.ORDEN_ASIGNADA || it.estado == OrdenStatus.EN_ATENCION
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HomeBlueHeader(
                firstName = firstName,
                roleLabel = session?.role?.displayName ?: "Conductor",
                cediLabel = session?.cedi ?: "CEDIS CALI",
                userCode = session?.username ?: "BUPAS",
                initials = initials,
                isDriver = isDriver,
                assignedCount = assignedCount,
                pendingSyncCount = pendingSyncCount,
                inAttentionCount = inAttentionCount,
                onSyncClick = onSyncClick
            )
        }

        if (isOfflineMode) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    BupasOfflineBanner(
                        subtitle = "Estás trabajando con datos locales. Los cambios se enviarán al recuperar señal."
                    )
                }
            }
        }

        if (initialSyncState.isRunning || initialSyncState.hasPartialErrors) {
            item {
                InitialSyncProgressBanner(
                    syncState = initialSyncState,
                    onClick = onSyncClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (isDriver) {
            item {
                DriverNextStopSection(
                    order = nextStopOrder,
                    onOpenOrderDetail = onOpenOrderDetail,
                    onViewAllOrders = onNavigateToOrders,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            item {
                DriverSyncSummarySection(
                    pendingOrders = orders.filter { it.isPendingSync },
                    onOpenOrderDetail = onOpenOrderDetail,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            item {
                ExecutiveQuickActionsGrid(
                    pendingSyncCount = pendingSyncCount,
                    onCreateOrderClick = onCreateOrderClick,
                    onNavigateToOrders = onNavigateToOrders,
                    onNavigateToActas = onNavigateToActas,
                    onSyncClick = onSyncClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            item {
                TodayOrdersPreviewSection(
                    orders = orders.take(2),
                    onOpenOrderDetail = onOpenOrderDetail,
                    onViewAllOrders = onNavigateToOrders,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item {
            TodaySummaryCountersCard(
                assignedCount = assignedCount,
                inAttentionCount = inAttentionCount,
                completedCount = completedCount,
                notCollectedCount = notCollectedCount,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun HomeBlueHeader(
    firstName: String,
    roleLabel: String,
    cediLabel: String,
    userCode: String,
    initials: String,
    isDriver: Boolean,
    assignedCount: Int,
    pendingSyncCount: Int,
    inAttentionCount: Int,
    onSyncClick: () -> Unit
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BupasTheme.extendedColors.primaryGradientStart,
                        BupasTheme.extendedColors.primaryGradientEnd
                    )
                ),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            )
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoeBrandMark(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    emblemColor = onPrimary,
                    modifier = Modifier.size(30.dp)
                )
                Column {
                    Text(
                        text = "Mayoristas Coexito",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary
                    )
                    Text(
                        text = "APP MÓVIL · COEXITO",
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimary.copy(alpha = 0.75f)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onSyncClick) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Sincronizar",
                        tint = onPrimary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = onPrimary.copy(alpha = 0.18f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = onPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Hola, $firstName",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = onPrimary
        )
        Text(
            text = "$roleLabel · $cediLabel",
            style = MaterialTheme.typography.bodySmall,
            color = onPrimary.copy(alpha = 0.85f)
        )

        Spacer(modifier = Modifier.height(12.dp))
        if (isDriver) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeaderKpiTile(value = assignedCount.toString(), label = "ASIGNADAS", modifier = Modifier.weight(1f))
                HeaderKpiTile(value = pendingSyncCount.toString(), label = "EN COLA", modifier = Modifier.weight(1f))
                HeaderKpiTile(value = inAttentionCount.toString(), label = "POR CERRAR", modifier = Modifier.weight(1f))
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(color = onPrimary.copy(alpha = 0.16f), shape = CircleShape) {
                    Text(
                        text = userCode,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = onPrimary.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (pendingSyncCount == 0) "Todo sincronizado" else "$pendingSyncCount en cola",
                    style = MaterialTheme.typography.labelMedium,
                    color = onPrimary.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun HeaderKpiTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Surface(
        modifier = modifier,
        color = onPrimary.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = onPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = onPrimary.copy(alpha = 0.8f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DriverNextStopSection(
    order: OrdenRecoleccion?,
    onOpenOrderDetail: (String) -> Unit,
    onViewAllOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PRÓXIMA PARADA",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onViewAllOrders) {
                Text("Ver todas")
            }
        }
        if (order == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Text(
                    text = "No tienes paradas pendientes asignadas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onOpenOrderDetail(order.numeroSolicitud) },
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
                        Text(
                            text = "#${order.numeroSolicitud}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BupasStatusBadge(status = order.estado)
                    }
                    Text(
                        text = order.razonSocialCliente,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${order.direccionRecogida} · ${order.ciudad}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${order.articulos.sumOf { it.cantidadInicial }} unid · ${order.articulos.size} artículos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Abrir",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverSyncSummarySection(
    pendingOrders: List<OrdenRecoleccion>,
    onOpenOrderDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "COLA DE SINCRONIZACIÓN",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
        ) {
            if (pendingOrders.isEmpty()) {
                Text(
                    text = "Sin pendientes por sincronizar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pendingOrders.take(3).forEach { order ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOrderDetail(order.numeroSolicitud) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${order.numeroSolicitud} · ${order.razonSocialCliente}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Pendiente de envío",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = BupasTheme.extendedColors.warningContainer,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "En cola",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BupasTheme.extendedColors.warningContent,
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

@Composable
private fun ExecutiveQuickActionsGrid(
    pendingSyncCount: Int,
    onCreateOrderClick: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToActas: () -> Unit,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                title = "Crear orden",
                subtitle = "Nueva solicitud",
                icon = Icons.Default.AddCircleOutline,
                highlighted = true,
                onClick = onCreateOrderClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Consultar órdenes",
                subtitle = "Filtros y seguimiento",
                icon = Icons.Default.FormatListBulleted,
                highlighted = false,
                onClick = onNavigateToOrders,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                title = "Actas",
                subtitle = "Trazabilidad y PDF",
                icon = Icons.Default.Description,
                highlighted = false,
                onClick = onNavigateToActas,
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Sincronización",
                subtitle = if (pendingSyncCount == 0) "Al día" else "$pendingSyncCount en cola",
                icon = Icons.Default.Sync,
                highlighted = false,
                onClick = onSyncClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onSecondary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (highlighted) null else BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) contentColor else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = if (highlighted) 0.88f else 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TodayOrdersPreviewSection(
    orders: List<OrdenRecoleccion>,
    onOpenOrderDetail: (String) -> Unit,
    onViewAllOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ÓRDENES DE HOY",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onViewAllOrders) {
                Text("Ver todas")
            }
        }
        orders.forEach { order ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onOpenOrderDetail(order.numeroSolicitud) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${order.numeroSolicitud}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BupasStatusBadge(status = order.estado)
                    }
                    Text(
                        text = order.razonSocialCliente,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${order.articulos.sumOf { it.cantidadInicial }} unid · ${order.direccionRecogida}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TodaySummaryCountersCard(
    assignedCount: Int,
    inAttentionCount: Int,
    completedCount: Int,
    notCollectedCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "RESUMEN DE HOY",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryCounterCell(value = assignedCount, label = "Asignadas", modifier = Modifier.weight(1f))
                SummaryCounterCell(value = inAttentionCount, label = "En atención", modifier = Modifier.weight(1f))
                SummaryCounterCell(value = completedCount, label = "Recolectadas", modifier = Modifier.weight(1f))
                SummaryCounterCell(value = notCollectedCount, label = "Novedades", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun InitialSyncProgressBanner(
    syncState: InitialSyncState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val percent = (syncState.overallProgress * 100).toInt().coerceIn(0, 100)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (syncState.hasPartialErrors && !syncState.isRunning) {
                BupasTheme.extendedColors.warningContent
            } else {
                BupasTheme.extendedColors.borderDisabled
            }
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
                Text(
                    text = if (syncState.isRunning) {
                        "Sincronizando datos offline (${syncState.currentResourceName ?: "catálogos"})"
                    } else {
                        "Sincronización inicial parcial"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$percent %",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { syncState.overallProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            if (!syncState.isRunning && syncState.errorMessage != null) {
                Text(
                    text = syncState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = BupasTheme.extendedColors.warningContent
                )
            }
        }
    }
}

@Composable
private fun SummaryCounterCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
