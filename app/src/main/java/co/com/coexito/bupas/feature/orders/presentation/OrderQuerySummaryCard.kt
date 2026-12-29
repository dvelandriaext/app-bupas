package co.com.coexito.bupas.feature.orders.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasTextButton
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.feature.orders.domain.model.OrderQuerySummary
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SUMMARY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
internal fun OrderQuerySummaryCard(
    order: OrderQuerySummary,
    onViewDetailClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onViewActaClick: ((Long) -> Unit)? = null
) {
    val currencyFormatter = remember {
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).apply {
            maximumFractionDigits = 0
        }
    }
    val statusColors = resolveQueryStatusColors(order)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(BupasTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Solicitud: ${order.solicitudId}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "OM Oracle: ${order.recollectionOm.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = statusColors.first,
                    contentColor = statusColors.second,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = order.orderStatusDescription.ifBlank { "SIN ESTADO" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(BupasTheme.spacing.sm))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(BupasTheme.spacing.sm))

            Text(
                text = order.customerName.ifBlank { "-" },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "NIT: ${order.customerNit.ifBlank { "-" }} · Fecha: ${formatQuerySummaryDate(order.orderDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (order.branchLabel.isNotBlank() || order.sellerLabel.isNotBlank()) {
                Text(
                    text = listOfNotNull(
                        order.branchLabel.takeIf { it.isNotBlank() },
                        order.sellerLabel.takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.territoryName.isNotBlank()) {
                Text(
                    text = "Territorio: ${order.territoryName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.pickupAddress.isNotBlank()) {
                val locationSuffix = listOf(order.city, order.department)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                Text(
                    text = if (locationSuffix.isNotBlank()) {
                        "${order.pickupAddress} ($locationSuffix)"
                    } else {
                        order.pickupAddress
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = BupasTheme.spacing.xs)
                )
            }

            Spacer(modifier = Modifier.height(BupasTheme.spacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Peso: ${String.format(Locale.US, "%.1f", order.totalWeightKg)} kg · ${order.totalRequestedQuantity} unid",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Valor: ${currencyFormatter.format(order.totalOrderValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)) {
                    if (!order.actaNumber.isNullOrBlank() && onViewActaClick != null) {
                        BupasTextButton(
                            text = "Ver Acta",
                            onClick = { onViewActaClick(order.solicitudId) }
                        )
                    }
                    BupasTextButton(
                        text = "Ver detalle",
                        onClick = { onViewDetailClick(order.solicitudId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveQueryStatusColors(order: OrderQuerySummary): Pair<Color, Color> {
    val code = order.orderStatusCode.uppercase()
    val fieldStatus = order.fieldCollectionStatus.orEmpty().uppercase()
    return when {
        order.integrationError || code.contains("ERR") || fieldStatus == "NO_RECOLECTADA" ->
            BupasTheme.extendedColors.noRecolectada.containerColor to BupasTheme.extendedColors.noRecolectada.contentColor
        fieldStatus == "RECOLECCION_REALIZADA" ->
            BupasTheme.extendedColors.recoleccionRealizada.containerColor to BupasTheme.extendedColors.recoleccionRealizada.contentColor
        code.contains("ENVIANDO") || fieldStatus == "EN_ATENCION" ->
            BupasTheme.extendedColors.enAtencion.containerColor to BupasTheme.extendedColors.enAtencion.contentColor
        else ->
            BupasTheme.extendedColors.ordenAsignada.containerColor to BupasTheme.extendedColors.ordenAsignada.contentColor
    }
}

private fun formatQuerySummaryDate(dateIso: String): String {
    if (dateIso.isBlank()) return "-"
    return runCatching { LocalDate.parse(dateIso).format(SUMMARY_DATE_FORMATTER) }
        .getOrElse { dateIso }
}

@Preview(showBackground = true)
@Composable
private fun OrderQuerySummaryCardPreview() {
    BupasTheme {
        OrderQuerySummaryCard(
            order = OrderQuerySummary(
                solicitudId = 19594L,
                recollectionOm = "713444",
                orderDate = "2026-12-28",
                scheduledPickupDate = "2026-12-28",
                orderStatusCode = "ENV-ORCL",
                orderStatusDescription = "ENVIADO A ORACLE",
                fieldCollectionStatus = null,
                branchLabel = "500 - CEDI BQUILLA",
                sellerLabel = "500C007 - DIXON ENRIQUE MIND",
                territoryName = "BARRANQUILLA_ZONA_500-01",
                customerNit = "890300211-4",
                customerName = "SERVITECA DEL CARIBE S.A.S.",
                pickupAddress = "Cra 45 # 72-10",
                department = "Atlántico",
                city = "Barranquilla",
                devolutionTypeDescription = "POS-Posconsumo",
                totalRequestedQuantity = 18L,
                totalWeightKg = 261.0,
                totalOrderValue = 990000.0,
                actaNumber = null,
                integrationError = false
            ),
            onViewDetailClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
