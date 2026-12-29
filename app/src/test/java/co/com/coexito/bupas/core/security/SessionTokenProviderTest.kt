package co.com.coexito.bupas.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTokenProviderTest {

    private val provider = SessionTokenProvider()

    @Test
    fun `invalidating token prevents further requests from using it`() {
        provider.updateAccessToken("dummy-token")

        assertTrue(provider.invalidate())
        assertNull(provider.currentAccessToken())
        assertFalse(provider.invalidate())
    }

    @Test
    fun `blank token is not exposed to the network interceptor`() {
        provider.updateAccessToken(" ")

        assertEquals(null, provider.currentAccessToken())
    }
}
