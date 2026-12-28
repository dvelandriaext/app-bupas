package co.com.coexito.bupas.presentation.debug

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.core.network.HttpTraceEntry

/**
 * Superposición discreta para inspeccionar en tiempo real qué endpoint se está ejecutando
 * y qué errores HTTP o de red se presentaron (solo entornos DEV / TEST).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HttpTraceOverlay(
    modifier: Modifier = Modifier,
    viewModel: HttpTraceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        HttpTraceStatusPill(
            uiState = uiState,
            onClick = { showSheet = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 52.dp)
        )
    }

    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            HttpTraceSheetContent(
                uiState = uiState,
                onClear = viewModel::clearHistory
            )
        }
    }
}

@Composable
private fun HttpTraceStatusPill(
    uiState: HttpTraceUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = uiState.activeRequests.firstOrNull()
    val latestError = uiState.latestError
    val latest = uiState.history.firstOrNull()

    val (containerColor, contentColor, label) = when {
        active != null -> Triple(
            BupasTheme.extendedColors.infoContainer,
            BupasTheme.extendedColors.infoContent,
            "${active.method} ${compactPath(active.endpointPath)}"
        )
        latestError != null && latest == latestError -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            "ERR ${latestError.statusCode ?: "RED"} · ${compactPath(latestError.endpointPath)}"
        )
        uiState.errorCount > 0 -> Triple(
            BupasTheme.extendedColors.warningContainer,
            BupasTheme.extendedColors.warningContent,
            "API · ${uiState.errorCount} err"
        )
        latest != null -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "API ${latest.statusCode ?: "OK"} (${uiState.history.size})"
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "API"
        )
    }

    Surface(
        modifier = modifier
            .widthIn(max = 220.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.3f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (active != null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = contentColor
                )
            } else {
                Icon(
                    imageVector = if (latestError != null && latest == latestError) {
                        Icons.Default.ErrorOutline
                    } else {
                        Icons.Default.BugReport
                    },
                    contentDescription = "Monitor de endpoints",
                    modifier = Modifier.size(14.dp),
                    tint = contentColor
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HttpTraceSheetContent(
    uiState: HttpTraceUiState,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Monitor de Endpoints",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${uiState.activeRequests.size} en curso · ${uiState.history.size} registradas · ${uiState.errorCount} errores",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text("Limpiar")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.activeRequests.isNotEmpty()) {
                item {
                    Text(
                        text = "EN EJECUCIÓN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(uiState.activeRequests, key = { it.id }) { req ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = BupasTheme.extendedColors.infoContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${req.method} ${req.endpointPath}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Iniciada ${req.startedAtLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.history.isEmpty() && uiState.activeRequests.isEmpty()) {
                item {
                    Text(
                        text = "Aún no se han ejecutado peticiones HTTP en esta sesión.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                item {
                    Text(
                        text = "HISTORIAL",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(uiState.history, key = { it.id }) { entry ->
                    HttpTraceHistoryCard(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun HttpTraceHistoryCard(entry: HttpTraceEntry) {
    var expanded by remember { mutableStateOf(!entry.isSuccess) }
    val statusColors = if (entry.isSuccess) {
        BupasTheme.extendedColors.recoleccionRealizada
    } else {
        BupasTheme.extendedColors.noRecolectada
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.isSuccess) {
                BupasTheme.extendedColors.borderDisabled
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = statusColors.containerColor
                ) {
                    Text(
                        text = entry.statusCode?.toString() ?: "RED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColors.contentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${entry.durationMs} ms · ${entry.timestampLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${entry.method} ${entry.endpointPath}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!entry.errorSummary.isNullOrBlank()) {
                Text(
                    text = entry.errorSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (expanded) {
                Text(
                    text = entry.fullUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!entry.requestBody.isNullOrBlank()) {
                    TracePayloadBlock(title = "REQUEST", content = entry.requestBody)
                }
                val responseText = entry.responseBody ?: entry.errorDetail
                if (!responseText.isNullOrBlank()) {
                    TracePayloadBlock(title = "RESPONSE", content = responseText)
                }
            }
        }
    }
}

@Composable
private fun TracePayloadBlock(title: String, content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = content,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

private fun compactPath(path: String): String {
    val clean = path.removePrefix("/api").substringBefore('?')
    return if (clean.length > 26) "…${clean.takeLast(24)}" else clean
}
