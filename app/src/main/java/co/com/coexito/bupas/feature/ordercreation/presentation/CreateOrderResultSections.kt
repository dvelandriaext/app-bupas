package co.com.coexito.bupas.feature.ordercreation.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import java.text.NumberFormat
import java.util.Locale

/**
 * Orden creada (Lámina 18 · SPEC-003).
 */
fun LazyListScope.renderOrderCreatedStep(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String
) {
    val created = uiState.createdOrder ?: return
    val cediName = uiState.activeCedi?.branchName?.ifBlank { fallbackCedi } ?: fallbackCedi
    val weightFmt = String.format(Locale.forLanguageTag("es-CO"), "%.1f kg", created.totalWeightKg)
    val currencyFmt = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).apply {
        maximumFractionDigits = 0
    }

    item {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = BupasTheme.extendedColors.recoleccionRealizada.containerColor,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = BupasTheme.extendedColors.successAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = "Orden de recolección creada",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Text(
                text = created.message.ifBlank { "La solicitud continúa a planificación (OTM)." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            WizardPillBadge(
                text = if (created.integrationOutcome.equals("SUCCESS", ignoreCase = true)) {
                    "201 Created"
                } else {
                    created.orderStatusDescription.ifBlank { created.orderStatusCode }
                },
                containerColor = BupasTheme.extendedColors.recoleccionRealizada.containerColor,
                contentColor = BupasTheme.extendedColors.successAccent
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WizardKeyValueRow(label = "N.° de solicitud", value = created.orderId.toString())
                WizardKeyValueRow(label = "sourceOrder", value = created.sourceOrder)
                WizardKeyValueRow(
                    label = "Orden de compra (OM)",
                    value = created.recollectionOm?.takeIf { it.isNotBlank() } ?: "Pendiente"
                )
                WizardKeyValueRow(label = "CEDI", value = cediName)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WizardSectionLabel("TOTALES")
                Row(modifier = Modifier.fillMaxWidth()) {
                    OrderMetricCell(
                        value = created.totalQuantity.toString(),
                        label = "Unidades",
                        modifier = Modifier.weight(1f)
                    )
                    OrderMetricCell(
                        value = weightFmt,
                        label = "Peso total",
                        modifier = Modifier.weight(1f)
                    )
                    OrderMetricCell(
                        value = currencyFmt.format(created.totalAmount),
                        label = "Valor",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = BupasTheme.extendedColors.recoleccionRealizada.containerColor,
            border = BorderStroke(1.dp, BupasTheme.extendedColors.successAccent.copy(alpha = 0.25f))
        ) {
            Text(
                text = "Sincronizada con el backend. El acta se generará al cerrar la recolección.",
                style = MaterialTheme.typography.bodySmall,
                color = BupasTheme.extendedColors.successAccent,
                modifier = Modifier.padding(14.dp)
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WizardSectionLabel("QUÉ SIGUE")
                NextStepRow(stepNumber = 1, text = "Planificación en OTM y asignación de la OM.")
                NextStepRow(stepNumber = 2, text = "Asignación al conductor para la recolección.")
                NextStepRow(stepNumber = 3, text = "Acta Respel y envío por correo al cliente.")
            }
        }
    }
}

/**
 * Orden encolada por timeout o fallo de red (Lámina 19 · SPEC-003).
 */
fun LazyListScope.renderOrderQueuedOfflineStep(
    uiState: CreateOrderWizardUiState
) {
    val customerName = uiState.customerDetail?.businessName
        ?: uiState.selectedCustomer?.businessName.orEmpty()
    val weightFmt = String.format(Locale.forLanguageTag("es-CO"), "%.1f kg", uiState.estimatedWeightKg)
    val reasonDetail = uiState.queuedReasonMessage?.takeIf { it.isNotBlank() }
        ?: "La orden quedó en la cola de salida y se reenviará conservando el mismo Idempotency-Key."

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = BupasTheme.extendedColors.warningContainer,
            border = BorderStroke(1.dp, BupasTheme.extendedColors.warningContent.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = BupasTheme.extendedColors.warningContent,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Envío encolado para reintento",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = BupasTheme.extendedColors.warningContent
                    )
                    Text(
                        text = reasonDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = BupasTheme.extendedColors.warningContent
                    )
                }
            }
        }
    }

    item {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BupasTheme.extendedColors.warningContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = BupasTheme.extendedColors.warningContent,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "Pendiente de envío",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Conservamos exactamente el mismo Idempotency-Key para evitar órdenes duplicadas al reenviar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WizardKeyValueRow(label = "Cliente", value = customerName)
                WizardKeyValueRow(label = "Total", value = "${uiState.totalUnits} unid · $weightFmt")
                WizardKeyValueRow(label = "Idempotency-Key", value = uiState.idempotencyKey)
                WizardKeyValueRow(
                    label = "Estado",
                    value = "En cola · ${uiState.queuedRetryCount} ${if (uiState.queuedRetryCount == 1) "intento" else "intentos"}"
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Primer envío",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "al recuperar señal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { 0.3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = "Se reintenta con backoff; puedes seguir trabajando.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OrderMetricCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NextStepRow(stepNumber: Int, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = BupasTheme.extendedColors.infoContainer,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
