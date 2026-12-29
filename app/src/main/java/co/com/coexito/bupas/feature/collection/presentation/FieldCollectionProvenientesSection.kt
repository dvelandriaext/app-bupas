package co.com.coexito.bupas.feature.collection.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSectionCard
import co.com.coexito.bupas.core.designsystem.components.BupasTextButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.domain.shared.TerceroProveniente
import co.com.coexito.bupas.domain.shared.TipoBateriaProveniente

/**
 * Sección de gestión de terceros Provenientes (HU-006 CA 5, CA 6 y caso borde R2.2):
 * selector explícito `Sí`/`No`, validación de bloqueo cuando faltan Cantidades Acta,
 * y acciones de agregar, editar y eliminar provenientes antes del cierre.
 */
@Composable
fun CollectionProvenientesSection(
    aplicaProvenientes: Boolean,
    provenientes: List<TerceroProveniente>,
    provenientesGateError: String?,
    isReadOnly: Boolean,
    onAplicaChanged: (Boolean) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onRemoveClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BupasSectionCard(
        title = stringResource(R.string.provenientes_title),
        subtitle = if (aplicaProvenientes) {
            stringResource(R.string.provenientes_count, provenientes.size)
        } else {
            stringResource(R.string.provenientes_question)
        },
        modifier = modifier
    ) {
        ProvenientesSelectorRow(
            aplicaProvenientes = aplicaProvenientes,
            isReadOnly = isReadOnly,
            onAplicaChanged = onAplicaChanged
        )
        if (!provenientesGateError.isNullOrBlank()) {
            Text(
                text = provenientesGateError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (aplicaProvenientes) {
            ProvenientesListContent(
                provenientes = provenientes,
                isReadOnly = isReadOnly,
                onAddClick = onAddClick,
                onEditClick = onEditClick,
                onRemoveClick = onRemoveClick
            )
        }
    }
}

@Composable
private fun ProvenientesSelectorRow(
    aplicaProvenientes: Boolean,
    isReadOnly: Boolean,
    onAplicaChanged: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.provenientes_applies_short),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)) {
            FilterChip(
                selected = aplicaProvenientes,
                onClick = { onAplicaChanged(true) },
                enabled = !isReadOnly,
                modifier = Modifier.defaultMinSize(minHeight = BupasTheme.spacing.minTouchTarget),
                label = {
                    Text(
                        text = stringResource(R.string.action_yes),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
            FilterChip(
                selected = !aplicaProvenientes,
                onClick = { onAplicaChanged(false) },
                enabled = !isReadOnly,
                modifier = Modifier.defaultMinSize(minHeight = BupasTheme.spacing.minTouchTarget),
                label = {
                    Text(
                        text = stringResource(R.string.action_no),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
        }
    }
}

@Composable
private fun ProvenientesListContent(
    provenientes: List<TerceroProveniente>,
    isReadOnly: Boolean,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onRemoveClick: (String) -> Unit
) {
    provenientes.forEachIndexed { index, prov ->
        if (index > 0) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        ProvenienteItemRow(
            proveniente = prov,
            isReadOnly = isReadOnly,
            onEditClick = { onEditClick(prov.id) },
            onRemoveClick = { onRemoveClick(prov.id) }
        )
    }
    if (!isReadOnly) {
        BupasSecondaryButton(
            text = stringResource(R.string.action_add_provenientes),
            onClick = onAddClick,
            leadingIcon = Icons.Default.Add
        )
    }
}

@Composable
private fun ProvenienteItemRow(
    proveniente: TerceroProveniente,
    isReadOnly: Boolean,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BupasTheme.spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.provenientes_item_title,
                    proveniente.razonSocial,
                    proveniente.nit
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    R.string.provenientes_item_summary,
                    proveniente.tipoBateria.label,
                    proveniente.cantidadBaterias,
                    proveniente.telefono,
                    proveniente.correoElectronico
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!isReadOnly) {
            Row {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.defaultMinSize(
                        minWidth = BupasTheme.spacing.minTouchTarget,
                        minHeight = BupasTheme.spacing.minTouchTarget
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_proveniente),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier.defaultMinSize(
                        minWidth = BupasTheme.spacing.minTouchTarget,
                        minHeight = BupasTheme.spacing.minTouchTarget
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_proveniente),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun ProvenienteFormDialog(
    formState: TerceroProvenienteFormState,
    onEvent: (FieldCollectionUiEvent) -> Unit
) {
    val isEditing = formState.isEditMode
    AlertDialog(
        onDismissRequest = { onEvent(FieldCollectionUiEvent.OnDismissAddProvenienteDialog) },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (isEditing) {
                    stringResource(R.string.provenientes_edit_title)
                } else {
                    stringResource(R.string.provenientes_add_title)
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = { ProvenienteFormFields(formState = formState, onEvent = onEvent) },
        confirmButton = {
            BupasTextButton(
                text = if (isEditing) {
                    stringResource(R.string.action_save)
                } else {
                    stringResource(R.string.action_add)
                },
                onClick = { onEvent(FieldCollectionUiEvent.OnConfirmAddProveniente) }
            )
        },
        dismissButton = {
            BupasTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = { onEvent(FieldCollectionUiEvent.OnDismissAddProvenienteDialog) }
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProvenienteFormFields(
    formState: TerceroProvenienteFormState,
    onEvent: (FieldCollectionUiEvent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
    ) {
        BupasTextField(
            value = formState.nit,
            onValueChange = { onEvent(FieldCollectionUiEvent.OnProvenienteNitChanged(it)) },
            label = stringResource(R.string.label_nit_cedula),
            isRequired = true,
            isError = !formState.nitError.isNullOrBlank(),
            errorMessage = formState.nitError
        )
        BupasTextField(
            value = formState.razonSocial,
            onValueChange = { onEvent(FieldCollectionUiEvent.OnProvenienteRazonSocialChanged(it)) },
            label = stringResource(R.string.label_razon_social),
            isRequired = true,
            isError = !formState.razonSocialError.isNullOrBlank(),
            errorMessage = formState.razonSocialError
        )
        Text(
            text = stringResource(R.string.label_battery_type),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)) {
            TipoBateriaProveniente.entries.forEach { tipo ->
                FilterChip(
                    selected = formState.tipoBateria == tipo,
                    onClick = { onEvent(FieldCollectionUiEvent.OnProvenienteTipoChanged(tipo)) },
                    modifier = Modifier.defaultMinSize(minHeight = BupasTheme.spacing.minTouchTarget),
                    label = { Text(text = tipo.label) }
                )
            }
        }
        BupasTextField(
            value = formState.cantidadBaterias,
            onValueChange = { onEvent(FieldCollectionUiEvent.OnProvenienteCantidadChanged(it)) },
            label = stringResource(R.string.label_battery_quantity),
            isRequired = true,
            isError = !formState.cantidadError.isNullOrBlank(),
            errorMessage = formState.cantidadError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        BupasTextField(
            value = formState.telefono,
            onValueChange = { onEvent(FieldCollectionUiEvent.OnProvenienteTelefonoChanged(it)) },
            label = stringResource(R.string.label_phone),
            isRequired = true,
            isError = !formState.telefonoError.isNullOrBlank(),
            errorMessage = formState.telefonoError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        BupasTextField(
            value = formState.correoElectronico,
            onValueChange = { onEvent(FieldCollectionUiEvent.OnProvenienteCorreoChanged(it)) },
            label = stringResource(R.string.label_email),
            isRequired = true,
            isError = !formState.correoError.isNullOrBlank(),
            errorMessage = formState.correoError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
    }
}
