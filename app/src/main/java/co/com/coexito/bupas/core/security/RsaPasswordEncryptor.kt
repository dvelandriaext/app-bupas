package co.com.coexito.bupas.core.security

import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contrato para el cifrado de contraseñas previo al envío hacia BupasBackend (`/v2/login`,
 * `/v2/verify-2fa`, `/v2/reset-password`), homologado con `EncryptService` de `BupasFrontend`.
 */
interface PasswordEncryptor {
    fun encrypt(plainText: String): String
}

/**
 * Implementación RSA-OAEP (`SHA-256` + `MGF1(SHA-1)`) compatible con `EncryptService`
 * (`node-forge` en `BupasFrontend`) y `RSAService` (`RSA/ECB/OAEPWithSHA-256AndMGF1Padding`
 * en `BupasBackend`).
 */
@Singleton
class RsaPasswordEncryptor @Inject constructor(
    private val publicKeyBase64: String
) : PasswordEncryptor {

    override fun encrypt(plainText: String): String {
        require(publicKeyBase64.isNotBlank()) {
            "RSA public key is not configured for this build."
        }
        val publicKeyBytes = Base64.getMimeDecoder().decode(publicKeyBase64)
        val keySpec = X509EncodedKeySpec(publicKeyBytes)
        val publicKey = KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(keySpec)

        val oaepParams = OAEPParameterSpec(
            OAEP_DIGEST_ALGORITHM,
            MGF_ALGORITHM,
            MGF1ParameterSpec.SHA1,
            PSource.PSpecified.DEFAULT
        )
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, publicKey, oaepParams)

        val encryptedBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        return Base64.getEncoder().encodeToString(encryptedBytes)
    }

    companion object {
        private const val KEY_ALGORITHM = "RSA"
        private const val CIPHER_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"
        private const val OAEP_DIGEST_ALGORITHM = "SHA-256"
        private const val MGF_ALGORITHM = "MGF1"
    }
}
