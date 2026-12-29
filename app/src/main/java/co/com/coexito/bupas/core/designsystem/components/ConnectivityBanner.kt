package co.com.coexito.bupas.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme

enum class ConnectivityBannerStatus {
    OFFLINE,
    RESTORED
}

@Composable
fun ConnectivityBanner(
    status: ConnectivityBannerStatus?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = status != null,
        modifier = modifier.fillMaxWidth(),
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
    ) {
        if (status != null) {
            val isOffline = status == ConnectivityBannerStatus.OFFLINE
            val colorScheme = MaterialTheme.colorScheme
            val containerColor = if (isOffline) {
                colorScheme.errorContainer
            } else {
                colorScheme.primaryContainer
            }
            val contentColor = if (isOffline) {
                colorScheme.onErrorContainer
            } else {
                colorScheme.onPrimaryContainer
            }
            val message = if (isOffline) {
                "Sin conexión a Internet"
            } else {
                "Conexión restablecida"
            }
            val icon = if (isOffline) Icons.Outlined.WifiOff else Icons.Outlined.Wifi

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = BupasTheme.spacing.md,
                        vertical = BupasTheme.spacing.sm
                    )
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = containerColor,
                contentColor = contentColor,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = BupasTheme.spacing.md,
                        vertical = BupasTheme.spacing.sm
                    ),
                    horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(BupasTheme.spacing.lg)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectivityBannerPreview() {
    BupasTheme {
        ConnectivityBanner(status = ConnectivityBannerStatus.OFFLINE)
    }
}
