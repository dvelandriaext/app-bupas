package co.com.coexito.bupas.core.network

import android.util.Log
import co.com.coexito.bupas.data.remote.BackendErrorPayloadDto
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer

/**
 * Interceptor OkHttp que registra en [HttpTraceMonitor] y en Logcat (`BupasHttpTrace`)
 * cada endpoint en ejecución, su Request, su Response completo y el detalle de errores.
 */
@Singleton
class HttpTraceInterceptor @Inject constructor(
    private val traceMonitor: HttpTraceMonitor,
    private val json: Json
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method
        val endpointPath = buildEndpointLabel(request.url.encodedPath, request.url.encodedQuery)
        val fullUrl = request.url.toString()
        val requestBodyText = extractRequestBody(request)

        val requestId = traceMonitor.onRequestStarted(method, endpointPath, fullUrl)
        val startNs = System.nanoTime()
        logDebug("--> $method $endpointPath${requestBodyText?.let { " | REQ: $it" }.orEmpty()}")

        return try {
            val response = chain.proceed(request)
            val durationMs = (System.nanoTime() - startNs) / NANOS_PER_MS
            val rawResponseBody = peekResponseBody(response)

            if (response.isSuccessful) {
                logDebug("<-- ${response.code} $method $endpointPath (${durationMs}ms)${rawResponseBody?.let { " | RES: $it" }.orEmpty()}")
                traceMonitor.onRequestFinished(
                    requestId = requestId,
                    method = method,
                    endpointPath = endpointPath,
                    fullUrl = fullUrl,
                    statusCode = response.code,
                    isSuccess = true,
                    durationMs = durationMs,
                    requestBody = requestBodyText,
                    responseBody = rawResponseBody
                )
            } else {
                val (summary, detail) = extractErrorInfo(response.code, response.message, rawResponseBody)
                logError("<-- ERROR ${response.code} $method $endpointPath (${durationMs}ms): $summary${detail?.let { " | RES: $it" }.orEmpty()}")
                traceMonitor.onRequestFinished(
                    requestId = requestId,
                    method = method,
                    endpointPath = endpointPath,
                    fullUrl = fullUrl,
                    statusCode = response.code,
                    isSuccess = false,
                    durationMs = durationMs,
                    requestBody = requestBodyText,
                    responseBody = rawResponseBody,
                    errorSummary = summary,
                    errorDetail = detail
                )
            }
            response
        } catch (io: IOException) {
            val durationMs = (System.nanoTime() - startNs) / NANOS_PER_MS
            val summary = "${io.javaClass.simpleName}: ${io.message ?: "Error de red"}"
            logError("<-- NETWORK FAIL $method $endpointPath (${durationMs}ms): $summary")
            traceMonitor.onRequestFinished(
                requestId = requestId,
                method = method,
                endpointPath = endpointPath,
                fullUrl = fullUrl,
                statusCode = null,
                isSuccess = false,
                durationMs = durationMs,
                requestBody = requestBodyText,
                errorSummary = summary,
                errorDetail = io.stackTraceToString().take(MAX_BODY_CHARS)
            )
            throw io
        } catch (ex: Exception) {
            val durationMs = (System.nanoTime() - startNs) / NANOS_PER_MS
            val summary = "${ex.javaClass.simpleName}: ${ex.message ?: "Error inesperado"}"
            logError("<-- EXCEPTION $method $endpointPath (${durationMs}ms): $summary")
            traceMonitor.onRequestFinished(
                requestId = requestId,
                method = method,
                endpointPath = endpointPath,
                fullUrl = fullUrl,
                statusCode = null,
                isSuccess = false,
                durationMs = durationMs,
                requestBody = requestBodyText,
                errorSummary = summary,
                errorDetail = ex.stackTraceToString().take(MAX_BODY_CHARS)
            )
            throw ex
        }
    }

    private fun buildEndpointLabel(path: String, query: String?): String {
        return if (query.isNullOrBlank()) path else "$path?$query"
    }

    private fun extractRequestBody(request: Request): String? {
        val body = request.body ?: return null
        if (body.isDuplex() || body.isOneShot()) return null
        val path = request.url.encodedPath
        if (path.contains("login", ignoreCase = true) || path.contains("password", ignoreCase = true)) {
            return "[Cuerpo protegido]"
        }
        return runCatching {
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readUtf8().trim().takeIf { it.isNotEmpty() }?.take(MAX_BODY_CHARS)
        }.getOrNull()
    }

    private fun peekResponseBody(response: Response): String? {
        val contentType = response.body?.contentType()
        if (contentType != null && !contentType.subtype.contains("json", ignoreCase = true) &&
            !contentType.type.equals("text", ignoreCase = true)
        ) {
            return "[Binario: ${contentType}]"
        }
        return runCatching {
            response.peekBody(MAX_PEEK_BYTES).string().trim().takeIf { it.isNotEmpty() }?.take(MAX_BODY_CHARS)
        }.getOrNull()
    }

    private fun extractErrorInfo(
        code: Int,
        statusMessage: String,
        rawBody: String?
    ): Pair<String, String?> {
        if (rawBody.isNullOrBlank()) {
            return "HTTP $code $statusMessage" to null
        }

        val parsed = runCatching { json.decodeFromString<BackendErrorPayloadDto>(rawBody) }.getOrNull()
        val codePrefix = parsed?.code?.takeIf { it.isNotBlank() }?.let { "[$it] " }.orEmpty()
        val message = parsed?.message?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.errorDetail?.trim()?.takeIf { it.isNotEmpty() }
            ?: "HTTP $code"

        return "$codePrefix$message" to rawBody.take(MAX_BODY_CHARS)
    }

    private fun logDebug(message: String) {
        runCatching { Log.d(LOG_TAG, message) }
    }

    private fun logError(message: String) {
        runCatching { Log.e(LOG_TAG, message) }
    }

    private companion object {
        const val LOG_TAG = "BupasHttpTrace"
        const val NANOS_PER_MS = 1_000_000L
        const val MAX_PEEK_BYTES = 16_384L
        const val MAX_BODY_CHARS = 8_192
    }
}
