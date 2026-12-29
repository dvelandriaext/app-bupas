package co.com.coexito.bupas.feature.orders.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.orders.domain.model.OrderStatusOption
import co.com.coexito.bupas.feature.orders.domain.usecase.ValidateOrderQueryDateRangeUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class QueryDateTarget { START, END }

private val DISPLAY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
internal fun OrderQueryFiltersCard(
    uiState: OrderQueryUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onEvent: (OrderQueryUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDateTarget by remember { mutableStateOf<QueryDateTarget?>(null) }
    var showTerritoryPicker by remember { mutableStateOf(false) }
    var showSellerPicker by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Column(
            modifier = Modifier.padding(BupasTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Criterios de consulta",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${formatDisplayDate(uiState.startDate)} - ${formatDisplayDate(uiState.endDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Ocultar filtros" else "Mostrar filtros",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                QueryDateRangeFields(
                    startDate = uiState.startDate,
                    endDate = uiState.endDate,
                    dateRangeError = uiState.dateRangeError,
                    onPickStartDate = { activeDateTarget = QueryDateTarget.START },
                    onPickEndDate = { activeDateTarget = QueryDateTarget.END }
                )
                CediSelectorField(
                    cedis = uiState.cedis,
                    selectedCedi = uiState.selectedCedi,
                    locked = uiState.isCediLocked,
                    onSelected = { onEvent(OrderQueryUiEvent.OnCediSelected(it)) }
                )
                OrderStatusSelectorField(
                    statuses = uiState.orderStatuses,
                    selectedStatus = uiState.selectedStatus,
                    onSelected = { onEvent(OrderQueryUiEvent.OnStatusSelected(it)) }
                )
                SearchableSelectionField(
                    label = "Territorio",
                    value = uiState.selectedTerritory?.displayLabel ?: "Todos",
                    hasSelection = uiState.selectedTerritory != null,
                    locked = false,
                    leadingIcon = Icons.Default.Map,
                    onClick = { showTerritoryPicker = true },
                    onClear = { onEvent(OrderQueryUiEvent.OnTerritorySelected(null)) }
                )
                SearchableSelectionField(
                    label = "Vendedor",
                    value = uiState.selectedSeller?.displayLabel ?: "Todos",
                    hasSelection = uiState.selectedSeller != null,
                    locked = uiState.isSellerLocked,
                    leadingIcon = Icons.Default.PersonSearch,
                    onClick = { if (!uiState.isSellerLocked) showSellerPicker = true },
                    onClear = { onEvent(OrderQueryUiEvent.OnSellerSelected(null)) }
                )

                BupasPrimaryButton(
                    text = if (uiState.isLoadingOrders) "Consultando..." else "CONSULTAR",
                    leadingIcon = Icons.Default.Search,
                    isLoading = uiState.isLoadingOrders,
                    enabled = uiState.canSubmitQuery,
                    onClick = { onEvent(OrderQueryUiEvent.OnSearchClick) }
                )
            }
        }
    }

    activeDateTarget?.let { target ->
        val initialIso = when (target) {
            QueryDateTarget.START -> uiState.startDate
            QueryDateTarget.END -> uiState.endDate
        }
        OrderQueryDatePickerDialog(
            initialDateIso = initialIso,
            onDateConfirmed = { iso ->
                when (target) {
                    QueryDateTarget.START -> onEvent(OrderQueryUiEvent.OnStartDateSelected(iso))
                    QueryDateTarget.END -> onEvent(OrderQueryUiEvent.OnEndDateSelected(iso))
                }
                activeDateTarget = null
            },
            onDismiss = { activeDateTarget = null }
        )
    }

    if (showTerritoryPicker) {
        SearchableOptionBottomSheet(
            title = "Seleccionar territorio",
            searchPlaceholder = "Buscar por código o nombre",
            options = uiState.territories,
            optionLabel = { it.displayLabel },
            onSelect = {
                onEvent(OrderQueryUiEvent.OnTerritorySelected(it))
                showTerritoryPicker = false
            },
            onClearAll = {
                onEvent(OrderQueryUiEvent.OnTerritorySelected(null))
                showTerritoryPicker = false
            },
            onDismiss = { showTerritoryPicker = false }
        )
    }

    if (showSellerPicker) {
        SearchableOptionBottomSheet(
            title = "Seleccionar vendedor",
            searchPlaceholder = "Buscar por código o nombre",
            options = uiState.sellers,
            optionLabel = { it.displayLabel },
            onSearchTermChanged = { onEvent(OrderQueryUiEvent.OnSellerSearchQuery(it)) },
            onSelect = {
                onEvent(OrderQueryUiEvent.OnSellerSelected(it))
                showSellerPicker = false
            },
            onClearAll = {
                onEvent(OrderQueryUiEvent.OnSellerSelected(null))
                showSellerPicker = false
            },
            onDismiss = { showSellerPicker = false }
        )
    }
}

@Composable
private fun QueryDateRangeFields(
    startDate: String,
    endDate: String,
    dateRangeError: String?,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)) {
        Text(
            text = "Rango de fechas *",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
        ) {
            DateFieldButton(
                prefix = "Desde",
                dateIso = startDate,
                isError = dateRangeError != null,
                onClick = onPickStartDate,
                modifier = Modifier.weight(1f)
            )
            DateFieldButton(
                prefix = "Hasta",
                dateIso = endDate,
                isError = dateRangeError != null,
                onClick = onPickEndDate,
                modifier = Modifier.weight(1f)
            )
        }
        if (!dateRangeError.isNullOrBlank()) {
            Text(
                text = dateRangeError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DateFieldButton(
    prefix: String,
    dateIso: String,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = BupasTheme.spacing.minTouchTarget),
        shape = MaterialTheme.shapes.small,
        border = if (isError) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null
    ) {
        Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.size(6.dp))
        Column {
            Text(
                text = prefix,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatDisplayDate(dateIso),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CediSelectorField(
    cedis: List<CediBranch>,
    selectedCedi: CediBranch?,
    locked: Boolean,
    onSelected: (CediBranch?) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val displayValue = selectedCedi?.let(::formatCediLabel) ?: "Todos"

    Box(modifier = Modifier.fillMaxWidth()) {
        SelectorBox(
            label = "CEDI",
            value = displayValue,
            locked = locked,
            trailingIcon = if (locked) Icons.Default.Lock else Icons.Default.KeyboardArrowDown,
            onClick = { if (!locked) menuExpanded = true }
        )
        if (!locked) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Todos") },
                    onClick = {
                        menuExpanded = false
                        onSelected(null)
                    }
                )
                cedis.forEach { cedi ->
                    DropdownMenuItem(
                        text = { Text(formatCediLabel(cedi)) },
                        onClick = {
                            menuExpanded = false
                            onSelected(cedi)
                        }
                    )
                }
            }
        }
    }
}

private fun formatCediLabel(cedi: CediBranch): String =
    listOfNotNull(
        cedi.code.trim().takeIf { it.isNotEmpty() },
        cedi.branchName.trim().takeIf { it.isNotEmpty() }
    ).joinToString(" - ")

@Composable
private fun OrderStatusSelectorField(
    statuses: List<OrderStatusOption>,
    selectedStatus: OrderStatusOption?,
    onSelected: (OrderStatusOption?) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val displayValue = selectedStatus?.description ?: "Todos"

    Box(modifier = Modifier.fillMaxWidth()) {
        SelectorBox(
            label = "Estado de la solicitud",
            value = displayValue,
            locked = false,
            trailingIcon = Icons.Default.KeyboardArrowDown,
            onClick = { menuExpanded = true }
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Todos") },
                onClick = {
                    menuExpanded = false
                    onSelected(null)
                }
            )
            statuses.forEach { status ->
                DropdownMenuItem(
                    text = { Text(status.description) },
                    onClick = {
                        menuExpanded = false
                        onSelected(status)
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectorBox(
    label: String,
    value: String,
    locked: Boolean,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val borderColor = BupasTheme.extendedColors.borderDisabled
    val containerColor = if (locked) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BupasTheme.spacing.minTouchTarget)
            .clickable(enabled = !locked, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (locked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SearchableSelectionField(
    label: String,
    value: String,
    hasSelection: Boolean,
    locked: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    val containerColor = if (locked) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BupasTheme.spacing.minTouchTarget)
            .clickable(enabled = !locked, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (locked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            when {
                locked -> Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                hasSelection -> IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar $label",
                        modifier = Modifier.size(18.dp)
                    )
                }
                else -> Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SearchableOptionBottomSheet(
    title: String,
    searchPlaceholder: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    onSearchTermChanged: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchTerm by remember { mutableStateOf("") }
    val filteredOptions = remember(options, searchTerm) {
        val term = searchTerm.trim()
        if (term.isEmpty()) options else options.filter { optionLabel(it).contains(term, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BupasTheme.spacing.md, vertical = BupasTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                BupasTextButton(text = "Todos", onClick = onClearAll)
            }
            BupasTextField(
                value = searchTerm,
                onValueChange = {
                    searchTerm = it
                    onSearchTermChanged?.invoke(it)
                },
                label = "Buscar",
                placeholder = searchPlaceholder
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
            ) {
                if (filteredOptions.isEmpty()) {
                    item {
                        Text(
                            text = "No se encontraron resultados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(filteredOptions) { option ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(option) }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = optionLabel(option),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(BupasTheme.spacing.md))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderQueryDatePickerDialog(
    initialDateIso: String,
    onDateConfirmed: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val minAllowedDate = remember(today) {
        today.minusMonths(ValidateOrderQueryDateRangeUseCase.MAX_LOOKBACK_MONTHS)
    }
    val minMillis = remember(minAllowedDate) {
        minAllowedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val maxMillis = remember(today) {
        today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val initialMillis = remember(initialDateIso) {
        runCatching {
            LocalDate.parse(initialDateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull() ?: maxMillis
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis in minMillis..maxMillis
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BupasTextButton(
                text = "Aceptar",
                onClick = {
                    val millis = datePickerState.selectedDateMillis ?: initialMillis
                    val selectedIso = Instant.ofEpochMilli(millis)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                        .toString()
                    onDateConfirmed(selectedIso)
                }
            )
        },
        dismissButton = {
            BupasTextButton(text = "Cancelar", onClick = onDismiss)
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

private fun formatDisplayDate(dateIso: String): String {
    if (dateIso.isBlank()) return "-"
    return runCatching { LocalDate.parse(dateIso).format(DISPLAY_DATE_FORMATTER) }
        .getOrElse { dateIso }
}
