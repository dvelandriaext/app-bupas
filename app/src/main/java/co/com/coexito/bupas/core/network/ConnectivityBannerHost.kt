package co.com.coexito.bupas.core.network

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.core.designsystem.components.ConnectivityBanner
import co.com.coexito.bupas.core.designsystem.components.ConnectivityBannerStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Immutable
data class ConnectivityUiState(
    val isOnline: Boolean?,
    val showConnectionRestored: Boolean
)

@Composable
fun rememberConnectivityState(isOnlineFlow: Flow<Boolean>): ConnectivityUiState {
    val nullableOnlineFlow = remember(isOnlineFlow) {
        isOnlineFlow.map<Boolean, Boolean?> { it }
    }
    val isOnline by nullableOnlineFlow.collectAsStateWithLifecycle(initialValue = null)
    var wasOffline by remember { mutableStateOf(false) }
    var showConnectionRestored by remember { mutableStateOf(false) }

    LaunchedEffect(isOnline) {
        when (isOnline) {
            false -> {
                wasOffline = true
                showConnectionRestored = false
            }
            true -> {
                if (wasOffline) {
                    showConnectionRestored = true
                    delay(CONNECTION_RESTORED_DURATION_MILLIS)
                    showConnectionRestored = false
                    wasOffline = false
                }
            }
            null -> Unit
        }
    }

    return ConnectivityUiState(
        isOnline = isOnline,
        showConnectionRestored = showConnectionRestored
    )
}

@Composable
fun ConnectivityBannerHost(
    isOnlineFlow: Flow<Boolean>,
    modifier: Modifier = Modifier
) {
    val state = rememberConnectivityState(isOnlineFlow)
    val status = when {
        state.isOnline == false -> ConnectivityBannerStatus.OFFLINE
        state.isOnline == true && state.showConnectionRestored ->
            ConnectivityBannerStatus.RESTORED
        else -> null
    }

    ConnectivityBanner(status = status, modifier = modifier)
}

private const val CONNECTION_RESTORED_DURATION_MILLIS = 2_500L
