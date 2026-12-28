package co.com.coexito.bupas.presentation.collection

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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasErrorButton
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasQuantityStepper
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.components.SignaturePadWidget
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.domain.model.OrdenRecoleccion
import co.com.coexito.bupas.domain.model.OrdenStatus
import java.util.Locale

enum class CollectionFlowStep {
    QUANTITIES,
    PHOTOS,
    PROVENIENTES,
    CONFIRM_CLOSE,
    SIGNATURE,
    NOT_COLLECTED
}

/**
 * Flujo guiado paso a paso para Operación en Campo (SPEC-005 · Láminas 28–37),
 * conectado al estado y validaciones de [FieldCollectionViewModel].
 */
@Composable
fun FieldCollectionV2Content(
    uiState: FieldCollectionUiState,
    onEvent: (FieldCollectionUiEvent) -> Unit,
    onNavigateToActa: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val order = uiState.order ?: return
    if (uiState.isReadOnly) {
        CollectionResultSummaryStep(
            order = order,
            onNavigateToActa = onNavigateToActa,
            onBackClick = onBackClick,
            modifier = modifier
        )
        return
    }

    var currentStep by rememberSaveable {
        mutableStateOf(
            if (uiState.isNoRecolectadaSelected) CollectionFlowStep.NOT_COLLECTED
            else CollectionFlowStep.QUANTITIES
        )
    }
    var photoCount by rememberSaveable { mutableIntStateOf(0) }

    when (currentStep) {
        CollectionFlowStep.QUANTITIES -> QuantitiesCaptureStep(
            uiState = uiState,
            photoCount = photoCount,
            onEvent = onEvent,
            onOpenPhotos = { currentStep = CollectionFlowStep.PHOTOS },
            onOpenProvenientes = { currentStep = CollectionFlowStep.PROVENIENTES },
            onOpenNotCollected = {
                onEvent(FieldCollectionUiEvent.OnStatusSelected(OrdenStatus.NO_RECOLECTADA))
                currentStep = CollectionFlowStep.NOT_COLLECTED
            },
            onContinueToConfirm = {
                if (uiState.selectedStatus == OrdenStatus.ORDEN_ASIGNADA) {
                    onEvent(FieldCollectionUiEvent.OnStatusSelected(OrdenStatus.EN_ATENCION))
                }
                currentStep = CollectionFlowStep.CONFIRM_CLOSE
            },
            modifier = modifier
        )
        CollectionFlowStep.PHOTOS -> PhotoEvidenceStep(
            order = order,
            photoCount = photoCount,
            onAddPhoto = { if (photoCount < 4) photoCount++ },
            onBack = { currentStep = CollectionFlowStep.QUANTITIES },
            modifier = modifier
        )
        CollectionFlowStep.PROVENIENTES -> ProvenientesCaptureStep(
            uiState = uiState,
            onEvent = onEvent,
            onBack = { currentStep = CollectionFlowStep.QUANTITIES },
            modifier = modifier
        )
        CollectionFlowStep.CONFIRM_CLOSE -> ConfirmCloseStep(
            uiState = uiState,
            photoCount = photoCount,
            onEvent = onEvent,
            onOpenSignature = { currentStep = CollectionFlowStep.SIGNATURE },
            onBack = { currentStep = CollectionFlowStep.QUANTITIES },
            modifier = modifier
        )
        CollectionFlowStep.SIGNATURE -> DriverSignatureStep(
            order = order,
            firmaDigitalBase64 = uiState.firmaDigitalBase64,
            onSignatureCaptured = { base64 ->
                onEvent(FieldCollectionUiEvent.OnSignatureCaptured(base64))
                currentStep = CollectionFlowStep.CONFIRM_CLOSE
            },
            onSignatureCleared = { onEvent(FieldCollectionUiEvent.OnSignatureCleared) },
            onBack = { currentStep = CollectionFlowStep.CONFIRM_CLOSE },
            modifier = modifier
        )
        CollectionFlowStep.NOT_COLLECTED -> NotCollectedStep(
            uiState = uiState,
            onEvent = onEvent,
            onCancel = {
                onEvent(FieldCollectionUiEvent.OnStatusSelected(OrdenStatus.EN_ATENCION))
                currentStep = CollectionFlowStep.QUANTITIES
            },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuantitiesCaptureStep(
    uiState: FieldCollectionUiState,
    photoCount: Int,
    onEvent: (FieldCollectionUiEvent) -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenProvenientes: () -> Unit,
    onOpenNotCollected: () -> Unit,
    onContinueToConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val requestedTotal = uiState.articulos.sumOf { it.cantidadInicial }.coerceAtLeast(1)
    val currentTotal = uiState.totalsSummary.totalUnidades
    val adjustedCount = uiState.articulos.count { (it.cantidadActa ?: it.cantidadInicial) != it.cantidadInicial }
    var adjustmentSheetItemCode by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletGrid = maxWidth >= 840.dp
        if (isTabletGrid) {
            TabletCaptureGridLayout(
                uiState = uiState,
                photoCount = photoCount,
                requestedTotal = requestedTotal,
                currentTotal = currentTotal,
                adjustedCount = adjustedCount,
                onEvent = onEvent,
                onOpenPhotos = onOpenPhotos,
                onOpenProvenientes = onOpenProvenientes,
                onContinueToConfirm = onContinueToConfirm
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Total acta",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$currentTotal de $requestedTotal",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (currentTotal.toFloat() / requestedTotal.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (adjustedCount == 0) "Sin ajustes" else "$adjustedCount artículo(s) ajustado(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", uiState.totalsSummary.totalPesoKg)} kg",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BupasSecondaryButton(
                                text = "Evidencia ($photoCount/4)",
                                leadingIcon = Icons.Default.CameraAlt,
                                onClick = onOpenPhotos,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            BupasErrorButton(
                                text = "No recolectada",
                                onClick = onOpenNotCollected,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    items(uiState.articulos, key = { it.codigoArticulo }) { item ->
                        val qty = item.cantidadActa ?: item.cantidadInicial
                        val isAdjusted = qty != item.cantidadInicial
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable(enabled = isAdjusted) { adjustmentSheetItemCode = item.codigoArticulo },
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
                                        text = item.descripcion,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${item.codigoArticulo} · Sol. ${item.cantidadInicial}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isAdjusted) {
                                        Text(
                                            text = "Toca para agregar observación del ajuste",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                BupasQuantityStepper(
                                    quantity = qty,
                                    isAdjusted = isAdjusted,
                                    onDecrement = {
                                        if (qty > 0) {
                                            onEvent(FieldCollectionUiEvent.OnQuantityActaChanged(item.codigoArticulo, qty - 1))
                                            if (qty - 1 != item.cantidadInicial && uiState.observacionesCampo.isBlank()) {
                                                adjustmentSheetItemCode = item.codigoArticulo
                                            }
                                        }
                                    },
                                    onIncrement = {
                                        onEvent(FieldCollectionUiEvent.OnQuantityActaChanged(item.codigoArticulo, qty + 1))
                                    }
                                )
                            }
                        }
                    }
                }

                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BupasSecondaryButton(
                            text = "Provenientes",
                            onClick = onOpenProvenientes,
                            modifier = Modifier.weight(1f)
                        )
                        BupasPrimaryButton(
                            text = "Guardar y continuar",
                            onClick = onContinueToConfirm,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }
        }
    }

    val sheetItem = uiState.articulos.firstOrNull { it.codigoArticulo == adjustmentSheetItemCode }
    if (sheetItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftObservation by remember(sheetItem.codigoArticulo) {
            mutableStateOf(uiState.observacionesCampo)
        }
        ModalBottomSheet(
            onDismissRequest = { adjustmentSheetItemCode = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Observación del ajuste",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${sheetItem.codigoArticulo} · Solicitada ${sheetItem.cantidadInicial} → Acta ${sheetItem.cantidadActa ?: sheetItem.cantidadInicial}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BupasTextField(
                    value = draftObservation,
                    onValueChange = { draftObservation = it.take(500) },
                    label = "Observación del ajuste (COM-MOB_09)",
                    placeholder = "Explica la diferencia (obligatorio)...",
                    isRequired = true,
                    singleLine = false
                )
                BupasPrimaryButton(
                    text = "Guardar ajuste",
                    enabled = draftObservation.isNotBlank(),
                    onClick = {
                        onEvent(FieldCollectionUiEvent.OnObservacionesCampoChanged(draftObservation))
                        adjustmentSheetItemCode = null
                    }
                )
                TextButton(
                    onClick = { adjustmentSheetItemCode = null },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Cancelar")
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TabletCaptureGridLayout(
    uiState: FieldCollectionUiState,
    photoCount: Int,
    requestedTotal: Int,
    currentTotal: Int,
    adjustedCount: Int,
    onEvent: (FieldCollectionUiEvent) -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenProvenientes: () -> Unit,
    onContinueToConfirm: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(0.65f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CAPTURA DE CANTIDADES",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Total acta $currentTotal / $requestedTotal · Ajustes: $adjustedCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            items(uiState.articulos, key = { it.codigoArticulo }) { item ->
                val qty = item.cantidadActa ?: item.cantidadInicial
                val isAdjusted = qty != item.cantidadInicial
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.4f)) {
                            Text(text = item.descripcion, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(text = item.codigoArticulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "Sol: ${item.cantidadInicial}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(0.5f)
                        )
                        BupasQuantityStepper(
                            quantity = qty,
                            isAdjusted = isAdjusted,
                            onDecrement = {
                                if (qty > 0) onEvent(FieldCollectionUiEvent.OnQuantityActaChanged(item.codigoArticulo, qty - 1))
                            },
                            onIncrement = {
                                onEvent(FieldCollectionUiEvent.OnQuantityActaChanged(item.codigoArticulo, qty + 1))
                            }
                        )
                    }
                }
            }
            if (adjustedCount > 0) {
                item {
                    BupasTextField(
                        value = uiState.observacionesCampo,
                        onValueChange = { onEvent(FieldCollectionUiEvent.OnObservacionesCampoChanged(it)) },
                        label = "Observación del ajuste (COM-MOB_09)",
                        placeholder = "Escribe la observación del ajuste...",
                        isRequired = true,
                        singleLine = false
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(0.35f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        text = "RESUMEN DEL ACTA",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Text("Unidades: $currentTotal", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Peso: ${String.format(Locale.US, "%.1f", uiState.totalsSummary.totalPesoKg)} kg", style = MaterialTheme.typography.bodyMedium)
                    Text("Provenientes: ${uiState.provenientes.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Evidencias: $photoCount fotos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            BupasSecondaryButton(text = "Provenientes", onClick = onOpenProvenientes)
            BupasSecondaryButton(text = "Evidencia ($photoCount/4)", onClick = onOpenPhotos)
            Spacer(modifier = Modifier.weight(1f))
            BupasPrimaryButton(text = "Ir al cierre", onClick = onContinueToConfirm)
        }
    }
}

@Composable
private fun PhotoEvidenceStep(
    order: OrdenRecoleccion,
    photoCount: Int,
    onAddPhoto: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Evidencia fotográfica",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Orden #${order.numeroSolicitud} · Lote de baterías ($photoCount / 4 fotos)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onAddPhoto),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (photoCount < 4) "Tocar para capturar foto del lote" else "Máximo 4 fotos capturadas",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Lote completo", "Placa visible", "Buena luz").forEach { tag ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        BupasPrimaryButton(text = "Continuar", onClick = onBack)
    }
}

@Composable
private fun ProvenientesCaptureStep(
    uiState: FieldCollectionUiState,
    onEvent: (FieldCollectionUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CollectionProvenientesSection(
                    aplicaProvenientes = uiState.aplicaProvenientes,
                    provenientes = uiState.provenientes,
                    provenientesGateError = uiState.validationErrors.provenientesGateError,
                    isReadOnly = uiState.isReadOnly,
                    onAplicaChanged = { onEvent(FieldCollectionUiEvent.OnAplicaProvenientesChanged(it)) },
                    onAddClick = { onEvent(FieldCollectionUiEvent.OnOpenAddProvenienteDialog) },
                    onEditClick = { onEvent(FieldCollectionUiEvent.OnOpenEditProvenienteDialog(it)) },
                    onRemoveClick = { onEvent(FieldCollectionUiEvent.OnRemoveProveniente(it)) }
                )
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Box(modifier = Modifier.padding(16.dp)) {
                BupasPrimaryButton(text = "Guardar provenientes", onClick = onBack)
            }
        }
    }
}

@Composable
private fun ConfirmCloseStep(
    uiState: FieldCollectionUiState,
    photoCount: Int,
    onEvent: (FieldCollectionUiEvent) -> Unit,
    onOpenSignature: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSignature = !uiState.firmaDigitalBase64.isNullOrBlank()
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Confirmar cierre",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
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
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CloseKpi(value = "${uiState.totalsSummary.totalUnidades}", label = "Unidades acta")
                        CloseKpi(value = "$photoCount", label = "Fotos")
                        CloseKpi(value = "${uiState.provenientes.size}", label = "Provenientes")
                    }
                }
            }
            item {
                BupasTextField(
                    value = uiState.nombreResponsableEntrega,
                    onValueChange = { onEvent(FieldCollectionUiEvent.OnNombreResponsableChanged(it)) },
                    label = "Responsable de la entrega",
                    isRequired = true,
                    isError = uiState.validationErrors.nombreResponsableError != null,
                    errorMessage = uiState.validationErrors.nombreResponsableError
                )
            }
            item {
                BupasTextField(
                    value = uiState.identificacionResponsableEntrega,
                    onValueChange = { onEvent(FieldCollectionUiEvent.OnIdentificacionResponsableChanged(it)) },
                    label = "Documento",
                    isRequired = true,
                    isError = uiState.validationErrors.identificacionResponsableError != null,
                    errorMessage = uiState.validationErrors.identificacionResponsableError
                )
            }
            item {
                BupasTextField(
                    value = uiState.observacionesCampo,
                    onValueChange = { onEvent(FieldCollectionUiEvent.OnObservacionesCampoChanged(it)) },
                    label = "Observaciones de cierre",
                    singleLine = false
                )
            }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenSignature),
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
                        Text(
                            text = "Firma del conductor",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Surface(
                            color = if (hasSignature) BupasTheme.extendedColors.infoContainer else BupasTheme.extendedColors.warningContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (hasSignature) "Guardada" else "Pendiente",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (hasSignature) BupasTheme.extendedColors.infoContent else BupasTheme.extendedColors.warningContent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BupasSecondaryButton(
                    text = "Volver",
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                )
                BupasPrimaryButton(
                    text = if (hasSignature) "Finalizar" else "Firmar y finalizar",
                    leadingIcon = Icons.Default.Draw,
                    isLoading = uiState.isSaving,
                    onClick = {
                        if (!hasSignature) onOpenSignature() else onEvent(FieldCollectionUiEvent.OnFinalizeClick)
                    },
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun CloseKpi(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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

@Composable
private fun DriverSignatureStep(
    order: OrdenRecoleccion,
    firmaDigitalBase64: String?,
    onSignatureCaptured: (String) -> Unit,
    onSignatureCleared: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Firma del conductor",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Orden #${order.numeroSolicitud} · Firma dentro del recuadro",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SignaturePadWidget(
                firmaDigitalBase64 = firmaDigitalBase64,
                onSignatureCaptured = onSignatureCaptured,
                onSignatureCleared = onSignatureCleared
            )
        }
        BupasSecondaryButton(text = "Volver al cierre", onClick = onBack)
    }
}

@Composable
private fun NotCollectedStep(
    uiState: FieldCollectionUiState,
    onEvent: (FieldCollectionUiEvent) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reasons = listOf(
        "Cliente no disponible",
        "Dirección no encontrada",
        "Material no disponible",
        "Otro"
    )
    var selectedReason by rememberSaveable { mutableStateOf(reasons.first()) }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = BupasTheme.extendedColors.warningContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = BupasTheme.extendedColors.warningContent
                        )
                        Text(
                            text = "La orden se cerrará sin acta. Esta acción es terminal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BupasTheme.extendedColors.warningContent
                        )
                    }
                }
            }
            item {
                Text(
                    text = "MOTIVO DE LA NOVEDAD",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(reasons) { reason ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { selectedReason = reason },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedReason == reason, onClick = { selectedReason = reason })
                        Text(text = reason, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                BupasTextField(
                    value = uiState.detalleNovedad,
                    onValueChange = { onEvent(FieldCollectionUiEvent.OnDetalleNovedadChanged(it)) },
                    label = "Detalle de la novedad",
                    placeholder = "Describe qué impidió la recolección...",
                    isRequired = true,
                    singleLine = false,
                    isError = uiState.validationErrors.detalleNovedadError != null,
                    errorMessage = uiState.validationErrors.detalleNovedadError
                )
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BupasSecondaryButton(text = "Cancelar", onClick = onCancel, modifier = Modifier.weight(1f))
                BupasPrimaryButton(
                    text = "Confirmar",
                    isLoading = uiState.isSaving,
                    onClick = { onEvent(FieldCollectionUiEvent.OnFinalizeClick) },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@Composable
private fun CollectionResultSummaryStep(
    order: OrdenRecoleccion,
    onNavigateToActa: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOfflineQueued = order.isPendingSync
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isOfflineQueued) BupasTheme.extendedColors.warningContainer else BupasTheme.extendedColors.infoContainer,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isOfflineQueued) Icons.Default.Schedule else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isOfflineQueued) BupasTheme.extendedColors.warningContent else BupasTheme.extendedColors.successAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = if (isOfflineQueued) "Pendiente de envío" else "Recolección finalizada",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Orden #${order.numeroSolicitud} · ${order.razonSocialCliente}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!order.numeroActaGenerada.isNullOrBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = BupasTheme.extendedColors.successAccent
                        )
                        Column {
                            Text(
                                text = "Acta ${order.numeroActaGenerada}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Generada y disponible en trazabilidad",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!order.numeroActaGenerada.isNullOrBlank()) {
                BupasSecondaryButton(
                    text = "Ver acta PDF",
                    onClick = { onNavigateToActa(order.numeroSolicitud) },
                    modifier = Modifier.weight(1f)
                )
            }
            BupasPrimaryButton(
                text = "Seguir trabajando",
                onClick = onBackClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
