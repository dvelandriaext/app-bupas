package co.com.coexito.bupas.feature.collection.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasQuantityActaField
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSectionCard
import co.com.coexito.bupas.core.designsystem.components.BupasSummaryTotalsBar
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.components.SignaturePadWidget
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.domain.shared.ArticuloBupas
import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.feature.collection.domain.usecase.CollectionTotalsSummary
import java.text.NumberFormat
import java.util.Locale

/**
 * Grilla de artículos BUPAS de la lista de precios del cliente (incluyendo referencias con
 * cantidad inicial `0`), recálculo dinámico de peso/valor y captura de Cantidad Acta (CA 4, CA 5, R2.3).
 */
@Composable
fun CollectionArticlesSection(
    articulos: List<ArticuloBupas>,
    totalsSummary: CollectionTotalsSummary,
    missingCodigos: Set<String>,
    invalidCodigos: Map<String, String>,
    isReadOnly: Boolean,
    onQuantityChanged: (String, Int?) -> Unit,
    onRawQuantityChanged: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BupasSectionCard(
        title = stringResource(R.string.collection_record_title),
        subtitle = stringResource(R.string.collection_record_subtitle),
        modifier = modifier
    ) {
        articulos.forEachIndexed { index, articulo ->
            if (index > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            val rowError = invalidCodigos[articulo.codigoArticulo]
                ?: if (articulo.codigoArticulo in missingCodigos) {
                    stringResource(R.string.collection_required_hint)
                } else {
                    null
                }
            ArticleCollectionRow(
                articulo = articulo,
                errorMessage = rowError,
                isReadOnly = isReadOnly,
                onQuantityChanged = { qty -> onQuantityChanged(articulo.codigoArticulo, qty) },
                onRawQuantityChanged = { raw -> onRawQuantityChanged(articulo.codigoArticulo, raw) }
            )
        }

        BupasSummaryTotalsBar(
            totalUnidades = totalsSummary.totalUnidades,
            totalPesoKg = totalsSummary.totalPesoKg,
            totalValorCompra = totalsSummary.totalValorCompra
        )
    }
}

@Composable
private fun ArticleCollectionRow(
    articulo: ArticuloBupas,
    errorMessage: String?,
    isReadOnly: Boolean,
    onQuantityChanged: (Int?) -> Unit,
    onRawQuantityChanged: (String) -> Unit
) {
    val isError = !errorMessage.isNullOrBlank()
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).apply {
        maximumFractionDigits = 0
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BupasTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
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
                R.string.item_initial_weight_value,
                articulo.cantidadInicial,
                String.format(Locale.US, "%.1f", articulo.pesoUnitarioKg),
                currencyFormat.format(articulo.valorCompraUnitario)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_cantidad_acta),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = stringResource(
                        R.string.item_weight_value,
                        String.format(Locale.US, "%.1f", articulo.pesoTotalKg),
                        currencyFormat.format(articulo.valorCompraTotal)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            BupasQuantityActaField(
                quantityActa = articulo.cantidadActa,
                onQuantityChange = onQuantityChanged,
                onRawQuantityChange = onRawQuantityChanged,
                readOnly = isReadOnly,
                isError = isError
            )
        }
        if (isError) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Sección de Confirmación Recolección con datos obligatorios de quien entrega,
 * observaciones finales y firma digital (`SignaturePadWidget`) (HU-006 CA 7).
 */
@Composable
fun CollectionConfirmationSection(
    nombreResponsable: String,
    identificacionResponsable: String,
    observacionesCampo: String,
    firmaDigitalBase64: String?,
    numeroActaGenerada: String?,
    nombreError: String?,
    identificacionError: String?,
    firmaError: String?,
    isReadOnly: Boolean,
    onNombreChanged: (String) -> Unit,
    onIdentificacionChanged: (String) -> Unit,
    onObservacionesChanged: (String) -> Unit,
    onSignatureCaptured: (String) -> Unit,
    onSignatureCleared: () -> Unit,
    modifier: Modifier = Modifier,
    canViewActaPdf: Boolean = true,
    onViewActaClick: (() -> Unit)? = null
) {
    BupasSectionCard(
        title = stringResource(R.string.collection_confirmation_title),
        subtitle = numeroActaGenerada?.let {
            stringResource(R.string.collection_confirmation_generated, it)
        } ?: stringResource(R.string.collection_confirmation_pending),
        modifier = modifier
    ) {
        BupasTextField(
            value = nombreResponsable,
            onValueChange = onNombreChanged,
            label = stringResource(R.string.label_responsible_name),
            placeholder = stringResource(R.string.placeholder_responsible_name),
            isRequired = true,
            isError = !nombreError.isNullOrBlank(),
            errorMessage = nombreError,
            readOnly = isReadOnly
        )
        BupasTextField(
            value = identificacionResponsable,
            onValueChange = onIdentificacionChanged,
            label = stringResource(R.string.label_id_document),
            placeholder = stringResource(R.string.placeholder_id_document),
            isRequired = true,
            isError = !identificacionError.isNullOrBlank(),
            errorMessage = identificacionError,
            readOnly = isReadOnly,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        BupasTextField(
            value = observacionesCampo,
            onValueChange = onObservacionesChanged,
            label = stringResource(R.string.label_final_observations),
            placeholder = stringResource(R.string.placeholder_final_observations),
            readOnly = isReadOnly,
            singleLine = false,
            minLines = 2
        )
        SignaturePadWidget(
            firmaDigitalBase64 = firmaDigitalBase64,
            onSignatureCaptured = onSignatureCaptured,
            onSignatureCleared = onSignatureCleared,
            label = stringResource(R.string.label_signature),
            isRequired = true,
            readOnly = isReadOnly,
            isError = !firmaError.isNullOrBlank(),
            errorMessage = firmaError
        )
        if (!numeroActaGenerada.isNullOrBlank() && onViewActaClick != null) {
            BupasSecondaryButton(
                text = stringResource(R.string.action_view_acta_named, numeroActaGenerada),
                onClick = onViewActaClick,
                enabled = canViewActaPdf
            )
        }
    }
}

/**
 * Acciones de guardado parcial y cierre definitivo de recolección (HU-006 CA 8).
 */
@Composable
fun CollectionActionsSection(
    isNoRecolectada: Boolean,
    isReadOnly: Boolean,
    isSaving: Boolean,
    onSaveDraftClick: () -> Unit,
    onFinalizeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isReadOnly) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
    ) {
        if (!isNoRecolectada) {
            BupasSecondaryButton(
                text = stringResource(R.string.action_save_progress),
                onClick = onSaveDraftClick,
                enabled = !isSaving
            )
        }
        BupasPrimaryButton(
            text = if (isNoRecolectada) {
                stringResource(R.string.action_register_no_collected)
            } else {
                stringResource(R.string.action_finish_collection)
            },
            onClick = onFinalizeClick,
            isLoading = isSaving,
            enabled = !isSaving
        )
    }
}

@Composable
fun CollectionResultSummaryStep(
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
