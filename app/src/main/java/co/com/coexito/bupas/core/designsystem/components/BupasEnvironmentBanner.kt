package co.com.coexito.bupas.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme

@Composable
fun BupasEnvironmentBanner(
    environment: AppEnvironment,
    modifier: Modifier = Modifier
) {
    val extendedColors = BupasTheme.extendedColors
    val (label, containerColor, contentColor) = when (environment) {
        AppEnvironment.DEV -> Triple(
            "AMBIENTE DE DESARROLLO · DEV",
            extendedColors.warningContainer,
            extendedColors.warningContent
        )
        AppEnvironment.TEST -> Triple(
            "AMBIENTE DE PRUEBAS · TEST",
            extendedColors.infoContainer,
            extendedColors.infoContent
        )
        AppEnvironment.PROD -> Triple(
            "PRODUCCIÓN · PROD",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(vertical = BupasTheme.spacing.xs),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BupasEnvironmentBannerPreview() {
    BupasTheme {
        Column {
            AppEnvironment.entries.forEach { environment ->
                BupasEnvironmentBanner(environment = environment)
            }
        }
    }
}
