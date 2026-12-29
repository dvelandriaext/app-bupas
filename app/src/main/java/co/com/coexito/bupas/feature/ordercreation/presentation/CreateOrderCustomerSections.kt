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
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.feature.ordercreation.domain.model.ClassificationOptionItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerSearchItem

/**
 * Paso 1 · Cliente (Lámina 10 · SPEC-003).
 */
fun LazyListScope.renderCustomerSearchStep(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String,
    onEvent: (CreateOrderWizardUiEvent) -> Unit
) {
    item {
        val cediName = uiState.activeCedi?.branchName?.ifBlank { fallbackCedi } ?: fallbackCedi
        val sellerCode = uiState.sessionContext?.sellerCode?.takeIf { it.isNotBlank() } ?: "-"
        WizardSectionLabel("CEDI")
        Spacer(modifier = Modifier.height(6.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Business,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = cediName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                WizardPillBadge(
                    text = sellerCode,
                    containerColor = BupasTheme.extendedColors.infoContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    item {
        WizardSectionLabel("BUSCAR CLIENTE")
        Spacer(modifier = Modifier.height(6.dp))
        BupasTextField(
            value = uiState.customerQuery,
            onValueChange = { onEvent(CreateOrderWizardUiEvent.OnCustomerQueryChanged(it)) },
            label = "Buscar cliente",
            placeholder = "Nombre, NIT o código...",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
        )
    }

    item {
        val sellerIdLabel = uiState.sessionContext?.sellerId?.let { "ID_VERP $it" }
            ?: uiState.sessionContext?.sellerCode?.let { "Vendedor $it" }
            ?: "Cartera online"
        val querySuffix = uiState.customerQuery.trim().takeIf { it.isNotEmpty() }
            ?.let { " para «$it»" }
            .orEmpty()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${uiState.customers.size} resultados$querySuffix",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = sellerIdLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (uiState.isSearchingCustomers) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }
    } else if (uiState.customerQuery.trim().length <= 3) {
        item {
            WizardEmptyNotice("Escribe más de 3 caracteres para buscar clientes por nombre, NIT o código.")
        }
    } else if (uiState.customers.isEmpty()) {
        item {
            WizardEmptyNotice("No se encontraron clientes activos para el criterio consultado.")
        }
    } else {
        items(uiState.customers, key = { "${it.clientId}_${it.nit}_${it.partySiteName}_${it.address}" }) { client ->
            CustomerSearchResultCard(
                client = client,
                selected = uiState.selectedCustomer?.clientId == client.clientId &&
                    uiState.selectedCustomer.nit == client.nit,
                onClick = { onEvent(CreateOrderWizardUiEvent.OnCustomerSelected(client)) }
            )
        }
    }

    item {
        WizardInfoBanner(
            text = "Los clientes se acotan a tu cartera (ID_VERP); el Ejecutivo Junior ve todos los CEDIs."
        )
    }
}

@Composable
private fun CustomerSearchResultCard(
    client: CustomerSearchItem,
    selected: Boolean,
    onClick: () -> Unit
) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = client.businessName.ifBlank { client.customerLabel },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "NIT ${client.nit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WizardPillBadge(
                        text = "Activo",
                        containerColor = BupasTheme.extendedColors.recoleccionRealizada.containerColor,
                        contentColor = BupasTheme.extendedColors.recoleccionRealizada.contentColor
                    )
                    if (client.city.isNotBlank()) {
                        Text(
                            text = client.city,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Ficha del cliente (Lámina 11 · SPEC-003) con selector de clasificación y correo alterno.
 */
fun LazyListScope.renderCustomerDetailStep(
    uiState: CreateOrderWizardUiState,
    fallbackCedi: String,
    onEvent: (CreateOrderWizardUiEvent) -> Unit
) {
    val detail = uiState.customerDetail
    val customer = uiState.selectedCustomer
    val businessName = detail?.businessName ?: customer?.businessName.orEmpty()
    val nit = detail?.nit ?: customer?.nit.orEmpty()
    val city = uiState.selectedAddress?.cityName?.ifBlank { customer?.city.orEmpty() }
        ?: customer?.city.orEmpty()
    val primaryEmail = uiState.selectedAddress?.primaryEmail?.takeIf { it.isNotBlank() }
        ?: detail?.primaryEmail?.takeIf { it.isNotBlank() }
        ?: customer?.email?.takeIf { it.isNotBlank() }
        ?: "Sin correo en ERP"

    item {
        CustomerDetailHeaderCard(
            businessName = businessName,
            nit = nit,
            city = city,
            classificationCode = uiState.selectedClassification?.code ?: detail?.defaultClassification.orEmpty(),
            priceListDescription = detail?.priceListDescription.orEmpty()
        )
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
                WizardSectionLabel("DATOS COMERCIALES")
                WizardKeyValueRow(
                    label = "Lista de precios",
                    value = detail?.priceListDescription?.ifBlank { "-" } ?: "-"
                )
                val sellerDisplay = listOfNotNull(
                    detail?.sellerCode?.takeIf { it.isNotBlank() },
                    detail?.sellerName?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "-" }
                WizardKeyValueRow(label = "Vendedor", value = sellerDisplay)
                WizardKeyValueRow(
                    label = "CEDI inicial",
                    value = detail?.initialCediName?.ifBlank { fallbackCedi } ?: fallbackCedi
                )
                WizardKeyValueRow(label = "Correo principal", value = primaryEmail)

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                ClassificationSelectorSection(
                    options = uiState.classificationOptions,
                    selected = uiState.selectedClassification,
                    editable = uiState.canChangeClassification,
                    onSelected = { onEvent(CreateOrderWizardUiEvent.OnClassificationSelected(it)) }
                )

                BupasTextField(
                    value = uiState.alternateEmail,
                    onValueChange = { onEvent(CreateOrderWizardUiEvent.OnAlternateEmailChanged(it)) },
                    label = "Correo alterno",
                    placeholder = "correo@cliente.com.co",
                    isError = !uiState.emailValidationError.isNullOrBlank(),
                    errorMessage = uiState.emailValidationError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
            }
        }
    }

    item {
        WizardInfoBanner(
            text = "La clasificación POS/INS se define en Coexito; si el ERP del cliente no tiene correo, se pedirá uno alterno al confirmar."
        )
    }

    item {
        val address = uiState.selectedAddress
        val addressText = if (address != null) {
            listOf(address.address, address.cityName, address.departmentName)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
        } else {
            "Sin direcciones registradas para el cliente."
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dirección de recogida",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Cambiar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            onEvent(CreateOrderWizardUiEvent.OnOpenAddressSelection)
                        }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = addressText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerDetailHeaderCard(
    businessName: String,
    nit: String,
    city: String,
    classificationCode: String,
    priceListDescription: String
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = businessName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf("NIT $nit", city).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WizardPillBadge(
                    text = "Activo",
                    containerColor = BupasTheme.extendedColors.recoleccionRealizada.containerColor,
                    contentColor = BupasTheme.extendedColors.recoleccionRealizada.contentColor
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (classificationCode.isNotBlank()) {
                    WizardPillBadge(
                        text = classificationCode,
                        containerColor = BupasTheme.extendedColors.infoContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
                if (priceListDescription.isNotBlank()) {
                    WizardPillBadge(
                        text = priceListDescription,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WizardPillBadge(
                    text = "Recolección",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ClassificationSelectorSection(
    options: List<ClassificationOptionItem>,
    selected: ClassificationOptionItem?,
    editable: Boolean,
    onSelected: (ClassificationOptionItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Clasificación",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!editable && selected != null) {
                Text(
                    text = "Fija por rol",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val isSelected = selected?.classificationTypeId == option.classificationTypeId
                FilterChip(
                    selected = isSelected,
                    onClick = { if (editable) onSelected(option) },
                    enabled = editable || isSelected,
                    label = {
                        Text(
                            text = option.name.ifBlank { option.code },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }
    }
}

@Composable
internal fun WizardSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun WizardKeyValueRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun WizardPillBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun WizardInfoBanner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = BupasTheme.extendedColors.infoContainer,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.infoContent.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = BupasTheme.extendedColors.infoContent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = BupasTheme.extendedColors.infoContent
            )
        }
    }
}

@Composable
internal fun WizardEmptyNotice(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
