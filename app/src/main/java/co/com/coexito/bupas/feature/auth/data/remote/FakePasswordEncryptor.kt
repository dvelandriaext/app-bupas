package co.com.coexito.bupas.feature.auth.data.remote

import co.com.coexito.bupas.core.security.PasswordEncryptor
import java.nio.charset.StandardCharsets
import java.util.Base64

class FakePasswordEncryptor : PasswordEncryptor {

    override fun encrypt(plainText: String): String =
        ENCRYPTED_PREFIX + Base64.getEncoder().encodeToString(
            plainText.toByteArray(StandardCharsets.UTF_8)
        )

    companion object {
        private const val ENCRYPTED_PREFIX = "fake:"

        fun decrypt(cipherText: String): String {
            require(cipherText.startsWith(ENCRYPTED_PREFIX)) {
                "Value is not fake-encrypted."
            }
            val encodedText = cipherText.removePrefix(ENCRYPTED_PREFIX)
            return String(Base64.getDecoder().decode(encodedText), StandardCharsets.UTF_8)
        }
    }
}
