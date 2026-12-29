package co.com.coexito.bupas.core.network

import co.com.coexito.bupas.core.security.SessionTokenProvider
import co.com.coexito.bupas.domain.shared.SessionInvalidator
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthHeaderInterceptorTest {

    private lateinit var server: MockWebServer
    private lateinit var tokenProvider: SessionTokenProvider
    private lateinit var clearSessionCount: AtomicInteger
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        tokenProvider = SessionTokenProvider().apply {
            updateAccessToken("jwt-access-token-123")
        }
        clearSessionCount = AtomicInteger(0)
        val invalidator = object : SessionInvalidator {
            override suspend fun clearSession() {
                clearSessionCount.incrementAndGet()
            }
        }
        val interceptor = AuthHeaderInterceptor(
            sessionInvalidator = invalidator,
            sessionTokenProvider = tokenProvider,
            applicationScope = CoroutineScope(UnconfinedTestDispatcher())
        )
        client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `adjunta Authorization Bearer en rutas protegidas y lo omite en rutas publicas`() {
        server.enqueue(MockResponse().setResponseCode(200))
        server.enqueue(MockResponse().setResponseCode(200))

        client.newCall(Request.Builder().url(server.url("/v2/orders")).build()).execute().close()
        client.newCall(Request.Builder().url(server.url("/v2/login")).build()).execute().close()

        val protectedRequest = server.takeRequest()
        val publicRequest = server.takeRequest()

        assertEquals("Bearer jwt-access-token-123", protectedRequest.getHeader("Authorization"))
        assertNull(publicRequest.getHeader("Authorization"))
        assertEquals(0, clearSessionCount.get())
    }

    @Test
    fun `respuesta 401 invalida el token en memoria y limpia la sesion para futuras peticiones`() {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(200))

        client.newCall(Request.Builder().url(server.url("/v2/orders")).build()).execute().close()

        assertNull(tokenProvider.currentAccessToken())
        assertEquals(1, clearSessionCount.get())

        client.newCall(Request.Builder().url(server.url("/v2/orders")).build()).execute().close()
        server.takeRequest()
        val secondRequest = server.takeRequest()
        assertNull(secondRequest.getHeader("Authorization"))
    }
}
