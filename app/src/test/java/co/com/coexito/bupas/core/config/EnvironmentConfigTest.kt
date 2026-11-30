package co.com.coexito.bupas.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvironmentConfigTest {

    @Test
    fun `ambientes dev y test exponen etiqueta sutil para UI`() {
        assertEquals("DEV", AppEnvironment.fromRaw("DEV").badgeLabel)
        assertEquals("TEST", AppEnvironment.fromRaw("TEST").badgeLabel)
        assertFalse(AppEnvironment.DEV.isProduction)
        assertFalse(AppEnvironment.TEST.isProduction)
    }

    @Test
    fun `ambiente productivo no expone etiqueta para mantener UI limpia`() {
        val prod = AppEnvironment.fromRaw("PROD")
        assertTrue(prod.isProduction)
        assertNull(prod.badgeLabel)
    }

    @Test
    fun `normalizeApiBaseUrl agrega slash final cuando se omite para evitar fallo en Retrofit`() {
        val normalized = EnvironmentConfig.normalizeApiBaseUrl(
            rawUrl = "http://10.0.2.2:8021/api",
            isEmulator = true
        )
        assertEquals("http://10.0.2.2:8021/api/", normalized)
    }

    @Test
    fun `normalizeApiBaseUrl traduce localhost y 127_0_0_1 a 10_0_2_2 en emulador Android`() {
        val fromLocalhost = EnvironmentConfig.normalizeApiBaseUrl(
            rawUrl = "http://localhost:8021/api",
            isEmulator = true
        )
        val fromLoopback = EnvironmentConfig.normalizeApiBaseUrl(
            rawUrl = "http://127.0.0.1:8021/api/",
            isEmulator = true
        )
        assertEquals("http://10.0.2.2:8021/api/", fromLocalhost)
        assertEquals("http://10.0.2.2:8021/api/", fromLoopback)
    }

    @Test
    fun `normalizeApiBaseUrl conserva localhost en dispositivos fisicos con adb reverse`() {
        val physicalDeviceUrl = EnvironmentConfig.normalizeApiBaseUrl(
            rawUrl = "http://localhost:8021/api",
            isEmulator = false
        )
        assertEquals("http://localhost:8021/api/", physicalDeviceUrl)
    }
}
