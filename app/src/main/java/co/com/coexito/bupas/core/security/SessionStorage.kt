package co.com.coexito.bupas.core.security

import java.nio.charset.StandardCharsets

interface SessionStorage {
    fun encrypt(
        plainText: String,
        associatedData: ByteArray = DEFAULT_ASSOCIATED_DATA
    ): String

    fun decrypt(
        cipherText: String,
        associatedData: ByteArray = DEFAULT_ASSOCIATED_DATA
    ): String

    companion object {
        val DEFAULT_ASSOCIATED_DATA: ByteArray = "bupas.session.v1".toByteArray(StandardCharsets.UTF_8)
    }
}
