package co.com.coexito.bupas.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClientHeadersInterceptorTest {

    @Test
    fun `adjunta cabeceras obligatorias en peticiones v1 de ordenes asignadas`() {
        var capturedRequest: Request? = null
        val client = OkHttpClient.Builder()
            .addInterceptor(
                ClientHeadersInterceptor(
                    deviceIdProvider = { "android-device-123" },
                    appVersion = "1.0.42"
                )
            )
            .addInterceptor { chain ->
                capturedRequest = chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client.newCall(
            Request.Builder()
                .url("http://localhost:8021/api/v1/ordenes-recoleccion/asignadas")
                .build()
        ).execute()

        assertEquals("MOBILE_ANDROID", capturedRequest?.header(ClientHeadersInterceptor.HEADER_CLIENT_CHANNEL))
        assertEquals("android-device-123", capturedRequest?.header(ClientHeadersInterceptor.HEADER_DEVICE_ID))
        assertEquals("1.0.42", capturedRequest?.header(ClientHeadersInterceptor.HEADER_APP_VERSION))
    }

    @Test
    fun `omite cabeceras de cliente en endpoints v2 de autenticacion e internos`() {
        val capturedRequests = mutableListOf<Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                ClientHeadersInterceptor(
                    deviceIdProvider = { "android-device-123" },
                    appVersion = "1.0.42"
                )
            )
            .addInterceptor { chain ->
                capturedRequests.add(chain.request())
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client.newCall(Request.Builder().url("http://localhost:8021/api/v2/login").build()).execute()
        client.newCall(Request.Builder().url("http://localhost:8021/api/v1/interno/cache/clear").build()).execute()

        assertEquals(2, capturedRequests.size)
        capturedRequests.forEach { req ->
            assertNull(req.header(ClientHeadersInterceptor.HEADER_CLIENT_CHANNEL))
            assertNull(req.header(ClientHeadersInterceptor.HEADER_DEVICE_ID))
            assertNull(req.header(ClientHeadersInterceptor.HEADER_APP_VERSION))
        }
    }
}
