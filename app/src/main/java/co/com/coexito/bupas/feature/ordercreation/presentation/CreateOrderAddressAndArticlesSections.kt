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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasQuantityStepper
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerArticleItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import java.util.Locale

/**
 * Paso 2 · Direcciones de recogida (Lámina 12 · SPEC-003).
 * Mantiene el botón `+ Nueva dirección` en diseño sin acción funcional por ahora.
 */
fun LazyListScope.renderAddressSelectionStep(
    uiState: CreateOrderWizardUiState,
    onEvent: (CreateOrderWizardUiEvent) -> Unit
) {
    if (uiState.addresses.isEmpty()) {
        item {
            WizardEmptyNotice("Este cliente no tiene direcciones geolocalizadas disponibles.")
        }
    } else {
        items(uiState.addresses, key = { it.addressKey }) { address ->
            AddressOptionCard(
                address = address,
                selected = uiState.selectedAddressKey == address.addressKey,
                onClick = { onEvent(CreateOrderWizardUiEvent.OnAddressSelected(address.addressKey)) }
            )
        }
    }

    item {
        OutlinedButton(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Nueva dirección",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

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
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = BupasTheme.extendedColors.warningContent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Las direcciones nuevas se guardan primero en Coexito y se sincronizan con Oracle; si Oracle rechaza, la orden no se puede crear.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BupasTheme.extendedColors.warningContent
                )
            }
        }
    }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Solo se listan direcciones geolocalizadas del cliente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddressOptionCard(
    address: CustomerPickupAddressItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val sourceBadgeLabel = if (address.isOracleSource) "Oracle" else "Coexito"
    val sourceColors = if (address.isOracleSource) {
        BupasTheme.extendedColors.recoleccionRealizada
    } else {
        BupasTheme.extendedColors.ordenAsignada
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.secondary else BupasTheme.extendedColors.borderDisabled
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (address.isOracleSource) "Sede principal" else "Sede Coexito",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    WizardPillBadge(
                        text = sourceBadgeLabel,
                        containerColor = sourceColors.containerColor,
                        contentColor = sourceColors.contentColor
                    )
                }
                Text(
                    text = listOf(address.address, address.cityName)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val meta = address.locationObservations.ifBlank {
                    address.cediName.takeIf { it.isNotBlank() }?.let { "CEDI: $it" }.orEmpty()
                }
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Paso 3 · Tipo de devolución y artículos (Lámina 14 · SPEC-003).
 */
fun LazyListScope.renderArticlesStep(
    uiState: CreateOrderWizardUiState,
    onEvent: (CreateOrderWizardUiEvent) -> Unit
) {
    item {
        DevolutionTypeSelectorCard(
            uiState = uiState,
            onSelect = { onEvent(CreateOrderWizardUiEvent.OnDevolutionTypeSelected(it)) }
        )
    }

    item {
        WizardSectionLabel("BUSCAR ARTÍCULO")
        Spacer(modifier = Modifier.height(6.dp))
        BupasTextField(
            value = uiState.articleQuery,
            onValueChange = { onEvent(CreateOrderWizardUiEvent.OnArticleQueryChanged(it)) },
            label = "Buscar artículo",
            placeholder = "Código o descripción...",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
        )
    }

    if (uiState.filteredArticles.isEmpty()) {
        item {
            WizardEmptyNotice("No hay artículos disponibles para el filtro o lista de precios del cliente.")
        }
    } else {
        item {
            ArticlesCatalogCard(
                articles = uiState.filteredArticles,
                quantities = uiState.quantities,
                selectedCount = uiState.selectedArticlesCount,
                totalUnits = uiState.totalUnits,
                onQuantityChanged = { refId, qty ->
                    onEvent(CreateOrderWizardUiEvent.OnQuantityChanged(refId, qty))
                }
            )
        }
    }
}

@Composable
private fun DevolutionTypeSelectorCard(
    uiState: CreateOrderWizardUiState,
    onSelect: (co.com.coexito.bupas.feature.ordercreation.domain.model.DevolutionTypeItem) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val classificationCode = uiState.selectedClassification?.code.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WizardSectionLabel("TIPO DE DEVOLUCIÓN")
            if (classificationCode.isNotBlank()) {
                WizardPillBadge(
                    text = classificationCode,
                    containerColor = BupasTheme.extendedColors.infoContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
        Box {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = !uiState.devolutionTypeReadOnly && uiState.devolutionTypes.size > 1) {
                        expanded = true
                    },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.selectedDevolutionType?.description ?: "Seleccionar...",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                uiState.devolutionTypes.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.description) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArticlesCatalogCard(
    articles: List<CustomerArticleItem>,
    quantities: Map<Long, Int>,
    selectedCount: Int,
    totalUnits: Int,
    onQuantityChanged: (Long, Int) -> Unit
) {
    var editingArticle by remember { mutableStateOf<CustomerArticleItem?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            articles.forEachIndexed { index, article ->
                val qty = quantities[article.referenceId] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingArticle = article }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = article.description,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val weightFormatted = String.format(Locale.forLanguageTag("es-CO"), "%.1f kg", article.unitWeightKg)
                        val meta = listOf(article.referenceCode, weightFormatted, article.bupasGroup)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BupasQuantityStepper(
                        quantity = qty,
                        onDecrement = { onQuantityChanged(article.referenceId, (qty - 1).coerceAtLeast(0)) },
                        onIncrement = { onQuantityChanged(article.referenceId, qty + 1) }
                    )
                }
                if (index < articles.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }

            HorizontalDivider(color = BupasTheme.extendedColors.borderDisabled)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$selectedCount artículos seleccionados",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$totalUnits unidades",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    editingArticle?.let { target ->
        ManualQuantityDialog(
            articleName = target.description,
            initialQuantity = quantities[target.referenceId] ?: 0,
            onDismiss = { editingArticle = null },
            onConfirm = { nextQty ->
                onQuantityChanged(target.referenceId, nextQty)
                editingArticle = null
            }
        )
    }
}

@Composable
private fun ManualQuantityDialog(
    articleName: String,
    initialQuantity: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var inputText by remember(initialQuantity) { mutableStateOf(initialQuantity.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Cantidad solicitada", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = articleName, style = MaterialTheme.typography.bodySmall)
                BupasTextField(
                    value = inputText,
                    onValueChange = { raw -> inputText = raw.filter { it.isDigit() }.take(6) },
                    label = "Unidades",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(inputText.toIntOrNull() ?: 0) }) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Validación de recogida (Lámina 15 · SPEC-003), ejecutada en el cliente.
 */
fun LazyListScope.renderPickupValidationStep(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String
) {
    val classification = uiState.selectedClassification
    val address = uiState.selectedAddress
    val customer = uiState.customerDetail
    val emailDisplay = uiState.alternateEmail.trim().ifBlank {
        address?.primaryEmail?.takeIf { it.isNotBlank() }
            ?: customer?.primaryEmail?.takeIf { it.isNotBlank() }
            ?: "-"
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
                shape = CircleShape,
                color = BupasTheme.extendedColors.recoleccionRealizada.containerColor,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CheckCircleOutline,
                        contentDescription = null,
                        tint = BupasTheme.extendedColors.successAccent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = "Validación exitosa",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Text(
                text = "El cliente está listo para la recolección con esta clasificación y dirección.",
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ValidationChecklistRow(
                    title = "Clasificación",
                    detail = "${classification?.code.orEmpty()} · ${classification?.description?.ifBlank { "habilitado" }.orEmpty()}"
                )
                ValidationChecklistRow(
                    title = "Dirección de recogida",
                    detail = listOfNotNull(
                        address?.address,
                        if (address?.isGeolocated == true) "geolocalizada" else address?.cityName
                    ).joinToString(" · ")
                )
                ValidationChecklistRow(
                    title = "Correo alterno",
                    detail = emailDisplay
                )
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
                text = "Validado en cliente para Oracle y Coexito. La orden usará la clasificación ${classification?.code.orEmpty()}.",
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WizardKeyValueRow(
                    label = "Cliente",
                    value = customer?.businessName ?: uiState.selectedCustomer?.businessName.orEmpty()
                )
                WizardKeyValueRow(
                    label = "NIT",
                    value = customer?.nit ?: uiState.selectedCustomer?.nit.orEmpty()
                )
                WizardKeyValueRow(
                    label = "CEDI",
                    value = uiState.activeCedi?.branchName?.ifBlank { fallbackCedi } ?: fallbackCedi
                )
            }
        }
    }
}

@Composable
private fun ValidationChecklistRow(title: String, detail: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
