package co.com.coexito.bupas.core.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecureSessionStorageTest {

    private val storage = SecureSessionStorage()

    @Test
    fun encryptsAndDecryptsSessionDataWithAndroidKeystoreUsingUniqueIvs() {
        val plaintext = """{"accessToken":"dummy-token"}"""

        val firstEncrypted = storage.encrypt(plaintext)
        val secondEncrypted = storage.encrypt(plaintext)

        assertNotEquals(plaintext, firstEncrypted)
        assertNotEquals(firstEncrypted, secondEncrypted)
        assertEquals(plaintext, storage.decrypt(firstEncrypted))
        assertEquals(plaintext, storage.decrypt(secondEncrypted))
    }

    @Test
    fun rejectsTamperedSessionCiphertext() {
        val encrypted = storage.encrypt("dummy-token")
        val tampered = encrypted.dropLast(2) + "AA"

        assertThrows(GeneralSecurityException::class.java) {
            storage.decrypt(tampered)
        }
    }

    @Test
    fun rejectsTamperedIvInEncryptedPayload() {
        val encrypted = storage.encrypt("dummy-token")
        val payload = Base64.getDecoder().decode(encrypted.removePrefix("v1:"))
        payload[0] = (payload[0].toInt() xor 0xFF).toByte()
        val tamperedIv = "v1:" + Base64.getEncoder().encodeToString(payload)

        assertThrows(GeneralSecurityException::class.java) {
            storage.decrypt(tamperedIv)
        }
    }

    @Test
    fun rejectsDecryptionWhenAssociatedDataDoesNotMatch() {
        val aadPrimary = "bupas.session.v1:key_a".toByteArray(StandardCharsets.UTF_8)
        val aadTampered = "bupas.session.v1:key_b".toByteArray(StandardCharsets.UTF_8)
        val encrypted = storage.encrypt("dummy-token", associatedData = aadPrimary)

        assertThrows(GeneralSecurityException::class.java) {
            storage.decrypt(encrypted, associatedData = aadTampered)
        }
    }
}
