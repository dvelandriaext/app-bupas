package co.com.coexito.bupas.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme

/**
 * Banner informativo persistente para operación offline (Mockups v2).
 */
@Composable
fun BupasOfflineBanner(
    subtitle: String,
    modifier: Modifier = Modifier,
    title: String = "Sin conexión"
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = BupasTheme.extendedColors.warningContainer,
        contentColor = BupasTheme.extendedColors.warningContent,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.warningContent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BupasTheme.spacing.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = BupasTheme.extendedColors.warningContent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = BupasTheme.extendedColors.warningContent
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BupasTheme.extendedColors.warningContent.copy(alpha = 0.9f)
                )
            }
        }
    }
}

/**
 * Indicador horizontal de pasos numerados para flujos guiados (ej. Nueva orden en 4 pasos).
 */
@Composable
fun BupasStepIndicator(
    steps: List<String>,
    currentStepIndex: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            val isCompleted = index < currentStepIndex
            val isCurrent = index == currentStepIndex
            val circleColor = when {
                isCompleted -> BupasTheme.extendedColors.successAccent
                isCurrent -> MaterialTheme.colorScheme.secondary
                else -> BupasTheme.extendedColors.primaryDisabledContainer
            }
            val contentColor = if (isCompleted || isCurrent) {
                MaterialTheme.colorScheme.onSecondary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(circleColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentColor
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = contentColor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (index < steps.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier
                        .width(20.dp)
                        .padding(bottom = 16.dp),
                    thickness = 2.dp,
                    color = if (isCompleted) {
                        BupasTheme.extendedColors.successAccent
                    } else {
                        BupasTheme.extendedColors.borderDisabled
                    }
                )
            }
        }
    }
}

/**
 * Control stepper `- [cantidad] +` para captura de cantidades en campo y creación de órdenes.
 */
@Composable
fun BupasQuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    isAdjusted: Boolean = false,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isAdjusted) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = "Cantidad ajustada",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
        }
        StepperCircleButton(
            icon = Icons.Default.Remove,
            contentDescription = "Disminuir cantidad",
            enabled = enabled && quantity > 0,
            onClick = onDecrement
        )
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(36.dp)
        )
        StepperCircleButton(
            icon = Icons.Default.Add,
            contentDescription = "Aumentar cantidad",
            enabled = enabled,
            onClick = onIncrement
        )
    }
}

@Composable
private fun StepperCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) BupasTheme.extendedColors.borderDisabled else BupasTheme.extendedColors.primaryDisabledContainer
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(18.dp),
                tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BupasV2ComponentsPreview() {
    BupasTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BupasOfflineBanner(subtitle = "Estás trabajando con datos locales. Última sincronización: hoy 14:32.")
            BupasStepIndicator(
                steps = listOf("Cliente", "Dirección", "Artículos", "Confirmar"),
                currentStepIndex = 2
            )
            BupasQuantityStepper(
                quantity = 15,
                onDecrement = {},
                onIncrement = {},
                isAdjusted = true
            )
        }
    }
}
