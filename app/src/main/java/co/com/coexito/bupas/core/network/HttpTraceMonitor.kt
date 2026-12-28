package co.com.coexito.bupas.core.network

import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class ActiveHttpRequest(
    val id: String,
    val method: String,
    val endpointPath: String,
    val fullUrl: String,
    val startedAtLabel: String
)

@Immutable
data class HttpTraceEntry(
    val id: String,
    val method: String,
    val endpointPath: String,
    val fullUrl: String,
    val statusCode: Int?,
    val isSuccess: Boolean,
    val durationMs: Long,
    val timestampLabel: String,
    val requestBody: String? = null,
    val responseBody: String? = null,
    val errorSummary: String? = null,
    val errorDetail: String? = null
)

/**
 * Monitor en memoria de las peticiones HTTP ejecutadas, sus Request/Response y errores,
 * para depuración visual en tiempo real en entornos DEV y TEST.
 */
@Singleton
class HttpTraceMonitor @Inject constructor() {

    private val _activeRequests = MutableStateFlow<List<ActiveHttpRequest>>(emptyList())
    val activeRequests: StateFlow<List<ActiveHttpRequest>> = _activeRequests.asStateFlow()

    private val _history = MutableStateFlow<List<HttpTraceEntry>>(emptyList())
    val history: StateFlow<List<HttpTraceEntry>> = _history.asStateFlow()

    fun onRequestStarted(method: String, endpointPath: String, fullUrl: String): String {
        val requestId = UUID.randomUUID().toString()
        val entry = ActiveHttpRequest(
            id = requestId,
            method = method,
            endpointPath = endpointPath,
            fullUrl = fullUrl,
            startedAtLabel = nowTimeLabel()
        )
        _activeRequests.update { current -> listOf(entry) + current }
        return requestId
    }

    fun onRequestFinished(
        requestId: String,
        method: String,
        endpointPath: String,
        fullUrl: String,
        statusCode: Int?,
        isSuccess: Boolean,
        durationMs: Long,
        requestBody: String? = null,
        responseBody: String? = null,
        errorSummary: String? = null,
        errorDetail: String? = null
    ) {
        _activeRequests.update { current -> current.filterNot { it.id == requestId } }
        val entry = HttpTraceEntry(
            id = requestId,
            method = method,
            endpointPath = endpointPath,
            fullUrl = fullUrl,
            statusCode = statusCode,
            isSuccess = isSuccess,
            durationMs = durationMs,
            timestampLabel = nowTimeLabel(),
            requestBody = requestBody,
            responseBody = responseBody,
            errorSummary = errorSummary,
            errorDetail = errorDetail
        )
        _history.update { current -> (listOf(entry) + current).take(MAX_HISTORY_ITEMS) }
    }

    fun clearHistory() {
        _history.value = emptyList()
    }

    private fun nowTimeLabel(): String {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
        return formatter.format(Date())
    }

    private companion object {
        const val MAX_HISTORY_ITEMS = 50
    }
}
