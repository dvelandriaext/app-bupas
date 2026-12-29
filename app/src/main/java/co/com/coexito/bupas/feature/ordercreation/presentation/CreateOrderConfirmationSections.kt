package co.com.coexito.bupas.feature.ordercreation.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerArticleItem
import java.text.NumberFormat
import java.util.Locale

/**
 * Paso 4 · Resumen completo de la orden antes de enviar (Lámina 16 · SPEC-003).
 */
fun LazyListScope.renderOrderConfirmationStep(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String,
    onEvent: (CreateOrderWizardUiEvent) -> Unit
) {
    val currencyFmt = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).apply {
        maximumFractionDigits = 0
    }
    val selectedLines = uiState.articles.filter { (uiState.quantities[it.referenceId] ?: 0) > 0 }

    item {
        ConfirmationSellerCediCard(
            uiState = uiState,
            fallbackCedi = fallbackCedi
        )
    }

    item {
        ConfirmationCustomerCard(uiState = uiState)
    }

    item {
        ConfirmationAddressCard(
            uiState = uiState,
            fallbackCedi = fallbackCedi
        )
    }

    item {
        ConfirmationOrderConfigCard(uiState = uiState)
    }

    item {
        ConfirmationArticlesCard(
            selectedLines = selectedLines,
            quantities = uiState.quantities,
            totalUnits = uiState.totalUnits,
            estimatedWeightKg = uiState.estimatedWeightKg,
            estimatedValue = uiState.estimatedValue,
            currencyFmt = currencyFmt
        )
    }

    item {
        WizardSectionLabel("OBSERVACIONES")
        Spacer(modifier = Modifier.height(6.dp))
        BupasTextField(
            value = uiState.observations,
            onValueChange = { onEvent(CreateOrderWizardUiEvent.OnObservationsChanged(it)) },
            label = "Observaciones de la orden",
            placeholder = "Observaciones de la orden (opcional, máx. 500)...",
            singleLine = false,
            minLines = 3
        )
    }

    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEvent(CreateOrderWizardUiEvent.OnConfirmationChanged(!uiState.confirmed)) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = uiState.confirmed,
                onCheckedChange = { onEvent(CreateOrderWizardUiEvent.OnConfirmationChanged(it)) },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary)
            )
            Text(
                text = "Confirmo que los datos del vendedor, cliente, dirección, clasificación, tipo de orden OM, tipo de devolución y cantidades son correctos.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    item {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Se enviará un Idempotency-Key nuevo en este intento.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConfirmationSellerCediCard(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String
) {
    val sellerName = uiState.customerDetail?.sellerName?.takeIf { it.isNotBlank() }
        ?: uiState.sessionContext?.fullName?.takeIf { it.isNotBlank() }
        ?: "No disponible"
    val sellerCode = uiState.sessionContext?.sellerCode?.takeIf { it.isNotBlank() }
        ?: uiState.customerDetail?.sellerCode?.takeIf { it.isNotBlank() }
        ?: "No disponible"
    val sellerId = (uiState.sessionContext?.sellerId ?: uiState.customerDetail?.sellerId)
        ?.toString()
        ?: "No disponible"
    val cedi = uiState.activeCedi
    val cediText = if (cedi != null) {
        val codeSuffix = cedi.code.takeIf { it.isNotBlank() }?.let { " · Cód. $it" }.orEmpty()
        "${cedi.branchName} (ID ${cedi.id}$codeSuffix)"
    } else {
        uiState.customerDetail?.initialCediName?.takeIf { it.isNotBlank() } ?: fallbackCedi
    }

    ConfirmationSectionCard(
        title = "VENDEDOR Y CEDI",
        icon = Icons.Default.Badge
    ) {
        ConfirmationSummaryRow(label = "Nombre vendedor", value = sellerName)
        ConfirmationSummaryRow(label = "Código vendedor", value = sellerCode)
        ConfirmationSummaryRow(label = "ID vendedor ERP", value = sellerId)
        ConfirmationSummaryRow(label = "CEDI de operación", value = cediText)
    }
}

@Composable
private fun ConfirmationCustomerCard(uiState: CreateOrderWizardUiState) {
    val detail = uiState.customerDetail
    val selected = uiState.selectedCustomer
    val address = uiState.selectedAddress
    val customerName = detail?.businessName?.takeIf { it.isNotBlank() }
        ?: selected?.businessName?.takeIf { it.isNotBlank() }
        ?: "No seleccionado"
    val nit = detail?.nit?.takeIf { it.isNotBlank() } ?: selected?.nit.orEmpty().ifBlank { "-" }
    val billingAccount = address?.billingAccount?.takeIf { it.isNotBlank() }
        ?: detail?.primaryBillingAccount?.takeIf { it.isNotBlank() }
        ?: selected?.billingAccount?.takeIf { it.isNotBlank() }
        ?: "No registrada"
    val priceList = detail?.priceListDescription?.takeIf { it.isNotBlank() } ?: "No definida"
    val primaryEmail = address?.primaryEmail?.takeIf { it.isNotBlank() }
        ?: detail?.primaryEmail?.takeIf { it.isNotBlank() }
        ?: selected?.email?.takeIf { it.isNotBlank() }
        ?: "Sin correo en ERP"
    val alternateEmail = uiState.alternateEmail.trim().ifBlank { "No aplica (usa principal)" }

    ConfirmationSectionCard(
        title = "CLIENTE",
        icon = Icons.Default.Business
    ) {
        ConfirmationSummaryRow(label = "Razón social", value = customerName)
        ConfirmationSummaryRow(label = "NIT", value = nit)
        ConfirmationSummaryRow(label = "Cuenta facturación", value = billingAccount)
        ConfirmationSummaryRow(label = "Lista de precios", value = priceList)
        ConfirmationSummaryRow(label = "Correo principal", value = primaryEmail)
        ConfirmationSummaryRow(label = "Correo alterno", value = alternateEmail)
    }
}

@Composable
private fun ConfirmationAddressCard(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String
) {
    val address = uiState.selectedAddress
    val sourceBadge = address?.addressSource?.ifBlank { "ORACLE" } ?: "Sin definir"
    val locationText = listOfNotNull(
        address?.cityName?.takeIf { it.isNotBlank() },
        address?.departmentName?.takeIf { it.isNotBlank() }
    ).joinToString(" · ").ifBlank { "No especificada" }
    val sourceId = if (address?.isOracleSource == true) {
        address.customerErpId?.let { "Oracle ERP · ID $it" } ?: "Oracle ERP"
    } else if (address != null) {
        address.bupasAddressId?.let { "${address.addressSource} · ID $it" } ?: address.addressSource
    } else {
        "No seleccionada"
    }
    val addressCedi = address?.cediName?.takeIf { it.isNotBlank() }
        ?: uiState.activeCedi?.branchName?.takeIf { it.isNotBlank() }
        ?: fallbackCedi

    ConfirmationSectionCard(
        title = "DIRECCIÓN DE RECOGIDA",
        icon = Icons.Default.LocationOn,
        badgeText = sourceBadge
    ) {
        ConfirmationSummaryRow(
            label = "Dirección",
            value = address?.address?.ifBlank { "No seleccionada" } ?: "No seleccionada"
        )
        ConfirmationSummaryRow(label = "Ciudad / Depto", value = locationText)
        ConfirmationSummaryRow(label = "Origen dirección", value = sourceId)
        ConfirmationSummaryRow(label = "CEDI asociado", value = addressCedi)
        if (!address?.locationObservations.isNullOrBlank()) {
            ConfirmationSummaryRow(
                label = "Obs. de acceso",
                value = address?.locationObservations.orEmpty()
            )
        }
    }
}

@Composable
private fun ConfirmationOrderConfigCard(uiState: CreateOrderWizardUiState) {
    val classification = uiState.selectedClassification
    val orderTypeOm = uiState.resolvedOrderTypeOm
    val devolution = uiState.selectedDevolutionType

    val classificationTitle = if (classification != null) {
        "${classification.code} · ${classification.name}"
    } else {
        "Sin definir"
    }
    val classificationDetail = if (classification != null) {
        val desc = classification.description.takeIf {
            it.isNotBlank() && !it.equals(classification.name, ignoreCase = true)
        }
        listOfNotNull(
            desc,
            classification.actaPrefix.takeIf { it.isNotBlank() }?.let { "Prefijo acta: $it" }
        ).joinToString(" · ")
    } else {
        ""
    }

    val orderTypeTitle = orderTypeOm?.description?.ifBlank { orderTypeOm.code } ?: "Sin definir"
    val orderTypeDetail = if (orderTypeOm != null) {
        "Código: ${orderTypeOm.code} · ID ${orderTypeOm.orderTypeOmId}"
    } else {
        ""
    }

    val devolutionTitle = devolution?.description?.ifBlank { devolution.code } ?: "Sin definir"
    val devolutionDetail = if (devolution != null) {
        "Código: ${devolution.code} · ID ${devolution.devolutionTypeId}"
    } else {
        ""
    }

    ConfirmationSectionCard(
        title = "CONFIGURACIÓN DE LA ORDEN",
        icon = Icons.Default.Settings
    ) {
        ConfirmationExplicitParameterBlock(
            label = "Tipo de clasificación",
            value = classificationTitle,
            detail = classificationDetail,
            badge = classification?.code
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        ConfirmationExplicitParameterBlock(
            label = "Tipo de orden OM",
            value = orderTypeTitle,
            detail = orderTypeDetail,
            badge = orderTypeOm?.code
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        ConfirmationExplicitParameterBlock(
            label = "Tipo de devolución",
            value = devolutionTitle,
            detail = devolutionDetail,
            badge = devolution?.code
        )
    }
}

@Composable
private fun ConfirmationArticlesCard(
    selectedLines: List<CustomerArticleItem>,
    quantities: Map<Long, Int>,
    totalUnits: Int,
    estimatedWeightKg: Double,
    estimatedValue: Double,
    currencyFmt: NumberFormat
) {
    val locale = Locale.forLanguageTag("es-CO")
    val weightFmt = String.format(locale, "%.1f kg", estimatedWeightKg)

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
                WizardSectionLabel("ARTÍCULOS SELECCIONADOS")
                WizardPillBadge(
                    text = "${selectedLines.size} líneas",
                    containerColor = BupasTheme.extendedColors.infoContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
            selectedLines.forEachIndexed { index, article ->
                val qty = quantities[article.referenceId] ?: 0
                val lineWeightFmt = String.format(locale, "%.1f kg", qty * article.unitWeightKg)
                val lineValueFmt = currencyFmt.format(qty * article.unitPurchaseValue)
                val unitWeightFmt = String.format(locale, "%.1f kg", article.unitWeightKg)
                val unitValueFmt = currencyFmt.format(article.unitPurchaseValue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${article.referenceCode} · ${article.description}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Grupo ${article.bupasGroup} · $unitWeightFmt/${article.unitMeasure} · $unitValueFmt c/u",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$qty ${article.unitMeasure}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$lineWeightFmt · $lineValueFmt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < selectedLines.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
            HorizontalDivider(color = BupasTheme.extendedColors.borderDisabled)
            ConfirmationSummaryRow(label = "Total unidades", value = "$totalUnits unid")
            ConfirmationSummaryRow(label = "Peso total estimado", value = weightFmt)
            ConfirmationSummaryRow(
                label = "Valor estimado compra",
                value = currencyFmt.format(estimatedValue),
                valueColor = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ConfirmationSectionCard(
    title: String,
    icon: ImageVector,
    badgeText: String? = null,
    content: @Composable () -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    WizardSectionLabel(title)
                }
                if (!badgeText.isNullOrBlank()) {
                    WizardPillBadge(
                        text = badgeText,
                        containerColor = BupasTheme.extendedColors.infoContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            content()
        }
    }
}

@Composable
private fun ConfirmationSummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun ConfirmationExplicitParameterBlock(
    label: String,
    value: String,
    detail: String,
    badge: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!badge.isNullOrBlank()) {
                WizardPillBadge(
                    text = badge,
                    containerColor = BupasTheme.extendedColors.infoContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (detail.isNotBlank()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
