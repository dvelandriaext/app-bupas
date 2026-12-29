package co.com.coexito.bupas.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessDeniedInterceptorTest {

    @Test
    fun `normaliza 403 sin propagar detalles del backend`() {
        val client = clientReturning(
            code = 403,
            body = """{"message":"private backend detail","customer":"sensitive"}"""
        )

        val response = client.newCall(
            Request.Builder().url("https://api.test/orders").build()
        ).execute()

        val errorBody = response.body?.string().orEmpty()
        assertEquals(403, response.code)
        assertTrue(errorBody.contains("ACCESS_DENIED"))
        assertTrue(errorBody.contains("Acceso denegado"))
        assertFalse(errorBody.contains("private backend detail"))
        assertFalse(errorBody.contains("sensitive"))
    }

    @Test
    fun `no altera respuestas que no sean 403`() {
        val client = clientReturning(code = 401, body = """{"message":"unauthorized"}""")

        val response = client.newCall(
            Request.Builder().url("https://api.test/orders").build()
        ).execute()

        assertEquals(401, response.code)
        assertEquals("""{"message":"unauthorized"}""", response.body?.string())
    }

    private fun clientReturning(code: Int, body: String): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(AccessDeniedInterceptor())
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("response")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
}
