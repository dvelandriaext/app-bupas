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
class RsaPasswordEncryptor @Inject constructor() : PasswordEncryptor {

    override fun encrypt(plainText: String): String {
        val publicKeyBytes = Base64.getMimeDecoder().decode(PUBLIC_KEY_BASE64)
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

        const val PUBLIC_KEY_BASE64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAsfOJ841JmB4YzMn3bKZW" +
                "rLyoToHaZiTM9T5ED8l7AednwVr65bt3eNmhhEJW3VJgoLKQ/iddHoG+klCjTaIF" +
                "uEB3a7SagcVIXYvDOwfQ5k28Emn4mlQ1lctn2h44s723Fg+jPvgCpCOM/LZVuJWm" +
                "LsaOv90CbPzyshASupHz3T5zW+B+MHZHco2SZn1U3+A0lBUTGY1dMc9y4ls6dJIj" +
                "Ks5FXIC8t0tA/KFrETMKh2tw7u2nijli0/eRLlvbRSS8IfR3toux6uZdjBPr6yCW" +
                "VbAy40hwWpMSR/UZj/uRSUNRX+S+s89n4y1zaMjprmUPqPifo5YdoACNlQXl5wcG" +
                "OQIDAQAB"
    }
}
