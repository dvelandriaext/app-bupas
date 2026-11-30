package co.com.coexito.bupas.presentation.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.BuildConfig
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSectionCard
import co.com.coexito.bupas.core.designsystem.components.BupasStatusBadge
import co.com.coexito.bupas.core.designsystem.components.BupasSummaryTotalsBar
import co.com.coexito.bupas.core.designsystem.components.BupasTopBar
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.domain.model.ArticuloBupas
import co.com.coexito.bupas.domain.model.OrdenRecoleccion
import co.com.coexito.bupas.domain.model.OrdenStatus
import java.util.Locale

@Composable
fun OrderDetailRoute(
    onBackClick: () -> Unit,
    onNavigateToFieldCollection: (String) -> Unit = {},
    onNavigateToActa: (String) -> Unit = {},
    viewModel: OrderDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!uiState.isLoading) {
            viewModel.onEvent(OrderDetailUiEvent.OnRetry)
        }
    }

    OrderDetailScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onNavigateToFieldCollection = onNavigateToFieldCollection,
        onNavigateToActa = onNavigateToActa,
        onEvent = viewModel::onEvent
    )
}

@Composable
fun OrderDetailScreen(
    uiState: OrderDetailUiState,
    onBackClick: () -> Unit,
    onEvent: (OrderDetailUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFieldCollection: (String) -> Unit = {},
    onNavigateToActa: (String) -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BupasTopBar(
                title = uiState.order?.numeroSolicitud ?: stringResource(R.string.order_detail_title),
                subtitle = uiState.order?.identificadorOm?.let {
                    stringResource(R.string.order_detail_om_subtitle, it)
                },
                environmentLabel = AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT).badgeLabel,
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> DetailLoadingState()
                uiState.errorMessage != null -> DetailErrorState(
                    message = uiState.errorMessage,
                    onRetry = { onEvent(OrderDetailUiEvent.OnRetry) }
                )
                uiState.order != null -> OrderDetailSectionsContent(
                    order = uiState.order,
                    canStartAttention = uiState.canStartAttention,
                    onStartAttentionClick = {
                        onNavigateToFieldCollection(uiState.order.numeroSolicitud)
                    },
                    onViewActaClick = {
                        onNavigateToActa(uiState.order.numeroSolicitud)
                    }
                )
            }
        }
    }
}

@Composable
private fun OrderDetailSectionsContent(
    order: OrdenRecoleccion,
    canStartAttention: Boolean,
    onStartAttentionClick: () -> Unit,
    onViewActaClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(BupasTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.md)
    ) {
        item {
            GeneralInfoSection(order = order)
        }
        item {
            FieldCollectionSection(order = order)
        }
        item {
            ProvenientesSection(order = order)
        }
        item {
            ConfirmationSection(
                order = order,
                canStartAttention = canStartAttention,
                onStartAttentionClick = onStartAttentionClick,
                onViewActaClick = onViewActaClick
            )
        }
    }
}

@Composable
private fun GeneralInfoSection(order: OrdenRecoleccion) {
    BupasSectionCard(
        title = stringResource(R.string.section_general_info),
        subtitle = stringResource(R.string.general_info_subtitle, order.cedi, order.fechaRecoleccion)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_current_status),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BupasStatusBadge(status = order.estado)
        }
        DetailLine(label = stringResource(R.string.label_client), value = order.razonSocialCliente)
        DetailLine(label = stringResource(R.string.label_nit), value = order.nitCliente)
        DetailLine(
            label = stringResource(R.string.label_address),
            value = stringResource(
                R.string.label_address_with_city,
                order.direccionRecogida,
                order.ciudad,
                order.departamento
            )
        )
        DetailLine(label = stringResource(R.string.label_return_type), value = order.tipoDevolucion)
        DetailLine(label = stringResource(R.string.label_seller), value = order.vendedor)
        DetailLine(label = stringResource(R.string.label_observations), value = order.observacionesIniciales)
    }
}

@Composable
private fun FieldCollectionSection(order: OrdenRecoleccion) {
    BupasSectionCard(
        title = stringResource(R.string.section_field_record),
        subtitle = stringResource(R.string.field_record_subtitle, order.articulos.size)
    ) {
        order.articulos.forEach { articulo ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = BupasTheme.spacing.xs)
            ) {
                Text(
                    text = stringResource(
                        R.string.item_code_description,
                        articulo.codigoArticulo,
                        articulo.descripcion
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.item_detail_line,
                        articulo.cantidadInicial,
                        articulo.cantidadActa?.toString() ?: stringResource(R.string.label_pending),
                        String.format(Locale.US, "%.1f", articulo.pesoUnitarioKg)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        BupasSummaryTotalsBar(
            totalUnidades = order.totalUnidadesActa,
            totalPesoKg = order.pesoTotalEstimadoKg,
            totalValorCompra = order.valorCompraTotalEstimado
        )
    }
}

@Composable
private fun ProvenientesSection(order: OrdenRecoleccion) {
    BupasSectionCard(
        title = stringResource(R.string.section_provenientes),
        subtitle = if (order.aplicaProvenientes) {
            stringResource(R.string.provenientes_applies)
        } else {
            stringResource(R.string.provenientes_not_applies)
        }
    ) {
        if (order.provenientes.isEmpty()) {
            Text(
                text = stringResource(R.string.provenientes_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            order.provenientes.forEach { prov ->
                DetailLine(
                    label = stringResource(
                        R.string.provenientes_item_title,
                        prov.razonSocial,
                        prov.nit
                    ),
                    value = stringResource(
                        R.string.provenientes_item_detail,
                        prov.tipoBateria.label,
                        prov.cantidadBaterias
                    )
                )
            }
        }
    }
}

@Composable
private fun ConfirmationSection(
    order: OrdenRecoleccion,
    canStartAttention: Boolean,
    onStartAttentionClick: () -> Unit,
    onViewActaClick: () -> Unit
) {
    val actionLabel = when (order.estado) {
        OrdenStatus.ORDEN_ASIGNADA -> stringResource(R.string.action_start_attention)
        OrdenStatus.EN_ATENCION, OrdenStatus.RECOLECCION_PARCIAL ->
            stringResource(R.string.action_continue_attention)
        OrdenStatus.NO_RECOLECTADA, OrdenStatus.RECOLECCION_REALIZADA ->
            stringResource(R.string.action_view_field_record)
    }

    BupasSectionCard(
        title = stringResource(R.string.section_confirmation),
        subtitle = order.numeroActaGenerada?.let {
            stringResource(R.string.confirmation_subtitle_generated, it)
        } ?: stringResource(R.string.confirmation_subtitle_pending)
    ) {
        BupasPrimaryButton(
            text = actionLabel,
            onClick = onStartAttentionClick,
            enabled = true
        )
        if (order.numeroActaGenerada != null) {
            BupasSecondaryButton(
                text = stringResource(R.string.action_view_acta_pdf, order.numeroActaGenerada),
                onClick = onViewActaClick,
                enabled = order.canViewActaPdf
            )
        }
        if (!canStartAttention) {
            Text(
                text = if (order.estado.isReadOnlyLocked) {
                    stringResource(R.string.order_read_only_notice, order.estado.displayName)
                } else {
                    stringResource(R.string.order_in_progress_notice, order.estado.displayName)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailLoadingState() {
    val loadingDescription = stringResource(R.string.loading_generic)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = loadingDescription },
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(modifier = Modifier.semantics {
            contentDescription = loadingDescription
        })
    }
}

@Composable
private fun DetailErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(BupasTheme.spacing.lg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.md)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            BupasPrimaryButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetry
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderDetailScreenPreview() {
    BupasTheme {
        OrderDetailScreen(
            uiState = OrderDetailUiState(
                isLoading = false,
                order = OrdenRecoleccion(
                    numeroSolicitud = "SOL-2026-00148",
                    identificadorOm = "OM-889450",
                    cedi = "CEDI Cali",
                    fechaRecoleccion = "2026-11-15",
                    nitCliente = "890.300.211-4",
                    razonSocialCliente = "Serviteca El Dorado S.A.S.",
                    direccionRecogida = "Av. 3N # 45-12",
                    departamento = "Valle del Cauca",
                    ciudad = "Cali",
                    vendedor = "Carlos Pérez",
                    tipoDevolucion = "POS-Posconsumo",
                    observacionesIniciales = "Recoger en bodega posterior.",
                    estado = OrdenStatus.ORDEN_ASIGNADA,
                    articulos = listOf(
                        ArticuloBupas(
                            codigoArticulo = "BUP-AUTO-42",
                            descripcion = "Batería Usada Auto 42R",
                            cantidadInicial = 15,
                            cantidadActa = null,
                            pesoUnitarioKg = 14.5,
                            valorCompraUnitario = 55000.0
                        )
                    )
                )
            ),
            onBackClick = {},
            onEvent = {}
        )
    }
}
