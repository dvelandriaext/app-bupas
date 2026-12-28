package co.com.coexito.bupas.core.network

import co.com.coexito.bupas.core.config.EnvironmentConfig
import kotlinx.serialization.json.Json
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

class ApiResultUnwrapInterceptorTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `desempaqueta data cuando BupasBackend responde Result exitoso`() {
        val envelopeJson = """
            {
              "success": true,
              "status": 200,
              "message": "Inicio de sesión exitoso.",
              "data": {
                "accessToken": "jwt.access.token",
                "refreshToken": "jwt.refresh.token",
                "required2FA": false
              },
              "timestamp": "2026-12-27T08:30:00-05:00"
            }
        """.trimIndent()

        val response = executeWithMockBody(code = 200, body = envelopeJson)

        assertTrue(response.isSuccessful)
        assertEquals(200, response.code)
        val unwrapped = response.body?.string().orEmpty()
        assertTrue(unwrapped.contains("\"accessToken\":\"jwt.access.token\""))
        assertTrue(unwrapped.contains("\"required2FA\":false"))
    }

    @Test
    fun `convierte respuesta Result con success false en HTTP error preservando mensaje`() {
        val errorEnvelope = """
            {
              "success": false,
              "status": 401,
              "message": "Usuario o contraseña inválido",
              "timestamp": "2026-12-27T08:30:00-05:00"
            }
        """.trimIndent()

        val response = executeWithMockBody(code = 200, body = errorEnvelope)

        assertFalse(response.isSuccessful)
        assertEquals(401, response.code)
        assertTrue(response.body?.string().orEmpty().contains("Usuario o contraseña inválido"))
    }

    @Test
    fun `deja intactos DTOs planos que no usan el envelope Result`() {
        val flatDto = """{"accessToken":"flat.token","required2FA":false}"""

        val response = executeWithMockBody(code = 200, body = flatDto)

        assertTrue(response.isSuccessful)
        assertEquals(flatDto, response.body?.string())
    }

    @Test
    fun `normalizeApiBaseUrl traduce localhost a 10_0_2_2 solo en emulador`() {
        assertEquals(
            "http://10.0.2.2:8021/api/",
            EnvironmentConfig.normalizeApiBaseUrl("http://localhost:8021/api", isEmulator = true)
        )
        assertEquals(
            "http://localhost:8021/api/",
            EnvironmentConfig.normalizeApiBaseUrl("http://localhost:8021/api", isEmulator = false)
        )
    }

    private fun executeWithMockBody(code: Int, body: String): Response {
        val client = OkHttpClient.Builder()
            .addInterceptor(ApiResultUnwrapInterceptor(json))
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("OK")
                    .body(body.toResponseBody("application/json; charset=utf-8".toMediaType()))
                    .build()
            }
            .build()

        val request = Request.Builder()
            .url("http://localhost:8021/api/v2/login")
            .build()
        return client.newCall(request).execute()
    }
}
