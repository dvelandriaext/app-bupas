package co.com.coexito.bupas.core.network

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.Interceptor
import okhttp3.Response

@Singleton
class HttpTraceInterceptor @Inject constructor(
    private val traceMonitor: HttpTraceMonitor
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method
        val endpoint = safeEndpointLabel(request.url.encodedPath)
        val host = "${request.url.scheme}://${request.url.host}"
        val requestId = traceMonitor.onRequestStarted(method, endpoint, host)
        val startedAtNanos = System.nanoTime()

        return try {
            val response = chain.proceed(request)
            val durationMillis = elapsedMillis(startedAtNanos)
            val errorSummary = if (response.isSuccessful) null else "HTTP ${response.code}"
            traceMonitor.onRequestFinished(
                requestId = requestId,
                method = method,
                endpointPath = endpoint,
                fullUrl = host,
                statusCode = response.code,
                isSuccess = response.isSuccessful,
                durationMs = durationMillis,
                errorSummary = errorSummary
            )
            response
        } catch (exception: IOException) {
            recordFailure(requestId, method, endpoint, host, startedAtNanos, exception)
            throw exception
        } catch (exception: Exception) {
            recordFailure(requestId, method, endpoint, host, startedAtNanos, exception)
            throw exception
        }
    }

    private fun recordFailure(
        requestId: String,
        method: String,
        endpoint: String,
        host: String,
        startedAtNanos: Long,
        exception: Exception
    ) {
        val durationMillis = elapsedMillis(startedAtNanos)
        val summary = exception.javaClass.simpleName
        traceMonitor.onRequestFinished(
            requestId = requestId,
            method = method,
            endpointPath = endpoint,
            fullUrl = host,
            statusCode = null,
            isSuccess = false,
            durationMs = durationMillis,
            errorSummary = summary
        )
    }

    private fun safeEndpointLabel(path: String): String = when {
        path.contains("verify-2fa", ignoreCase = true) -> "/auth/verify-2fa"
        path.contains("forgot-password", ignoreCase = true) -> "/auth/forgot-password"
        path.contains("reset-password", ignoreCase = true) -> "/auth/reset-password"
        path.contains("login", ignoreCase = true) -> "/auth/login"
        path.contains("logout", ignoreCase = true) -> "/auth/logout"
        path.contains("refresh", ignoreCase = true) -> "/auth/refresh"
        else -> "[endpoint redacted]"
    }

    private fun elapsedMillis(startedAtNanos: Long): Long =
        (System.nanoTime() - startedAtNanos) / NANOS_PER_MILLISECOND

    private companion object {
        const val NANOS_PER_MILLISECOND = 1_000_000L
    }
}
