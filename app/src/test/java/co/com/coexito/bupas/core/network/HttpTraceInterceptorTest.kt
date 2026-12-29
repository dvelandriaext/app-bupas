package co.com.coexito.bupas.core.network

import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpTraceInterceptorTest {

    @Test
    fun `registra peticion exitosa con codigo HTTP y duracion`() {
        val monitor = HttpTraceMonitor()
        val interceptor = HttpTraceInterceptor(monitor)
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client.newCall(Request.Builder().url("https://api.test/v1/clientes?filtro=nova").build()).execute().close()

        assertTrue(monitor.activeRequests.value.isEmpty())
        val entry = monitor.history.value.single()
        assertEquals("GET", entry.method)
        assertEquals("[endpoint redacted]", entry.endpointPath)
        assertEquals("https://api.test", entry.fullUrl)
        assertEquals(200, entry.statusCode)
        assertNull(entry.responseBody)
        assertTrue(entry.isSuccess)
    }

    @Test
    fun `registra error HTTP sin almacenar el cuerpo de respuesta`() {
        val monitor = HttpTraceMonitor()
        val interceptor = HttpTraceInterceptor(monitor)
        val errorJson = """{"code":"COM-MOB_15","message":"Faltan cabeceras obligatorias"}"""
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body(errorJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client.newCall(Request.Builder().url("https://api.test/v1/ordenes-recoleccion").build()).execute().close()

        val entry = monitor.history.value.single()
        assertFalse(entry.isSuccess)
        assertEquals(400, entry.statusCode)
        assertEquals("HTTP 400", entry.errorSummary)
        assertNull(entry.responseBody)
        assertNull(entry.errorDetail)
    }

    @Test
    fun `no conserva query ni cuerpos que puedan contener datos de sesion`() {
        val monitor = HttpTraceMonitor()
        val interceptor = HttpTraceInterceptor(monitor)
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"accessToken":"dummy-token","email":"driver@example.invalid"}"""
                        .toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val request = Request.Builder()
            .url("https://api.test/v1/orders/123?email=driver%40example.invalid")
            .post("""{"code":"123456","password":"test-password"}"""
                .toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().close()

        val entry = monitor.history.value.single()
        assertEquals("[endpoint redacted]", entry.endpointPath)
        assertEquals("https://api.test", entry.fullUrl)
        assertNull(entry.requestBody)
        assertNull(entry.responseBody)
    }

    @Test
    fun `registra falla de red cuando ocurre IOException`() {
        val monitor = HttpTraceMonitor()
        val interceptor = HttpTraceInterceptor(monitor)
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { _ ->
                throw IOException("timeout")
            }
            .build()

        try {
            client.newCall(Request.Builder().url("https://api.test/v1/autenticacion/sesion").build()).execute()
        } catch (_: IOException) {
            // Esperado
        }

        assertTrue(monitor.activeRequests.value.isEmpty())
        val entry = monitor.history.value.single()
        assertFalse(entry.isSuccess)
        assertNull(entry.statusCode)
        assertEquals("IOException", entry.errorSummary)
    }
}
