package co.com.coexito.bupas.presentation.debug

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.com.coexito.bupas.core.network.ActiveHttpRequest
import co.com.coexito.bupas.core.network.HttpTraceEntry
import co.com.coexito.bupas.core.network.HttpTraceMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class HttpTraceUiState(
    val activeRequests: List<ActiveHttpRequest> = emptyList(),
    val history: List<HttpTraceEntry> = emptyList()
) {
    val latestError: HttpTraceEntry?
        get() = history.firstOrNull { !it.isSuccess }

    val errorCount: Int
        get() = history.count { !it.isSuccess }
}

@HiltViewModel
class HttpTraceViewModel @Inject constructor(
    private val traceMonitor: HttpTraceMonitor
) : ViewModel() {

    val uiState: StateFlow<HttpTraceUiState> = combine(
        traceMonitor.activeRequests,
        traceMonitor.history
    ) { active, history ->
        HttpTraceUiState(activeRequests = active, history = history)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HttpTraceUiState()
    )

    fun clearHistory() {
        traceMonitor.clearHistory()
    }
}
