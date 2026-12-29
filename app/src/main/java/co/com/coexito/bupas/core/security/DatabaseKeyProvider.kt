package co.com.coexito.bupas.core.security

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseKeyProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val sessionStorage: SessionStorage
) {

    fun getOrCreateDatabasePassphrase(): ByteArray = synchronized(KEY_LOCK) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encryptedKey = prefs.getString(KEY_ENCRYPTED_DB_PASSPHRASE, null)
        if (!encryptedKey.isNullOrBlank()) {
            val decoded = runCatching {
                val base64Key = sessionStorage.decrypt(encryptedKey, DATABASE_KEY_AAD)
                Base64.getDecoder().decode(base64Key)
            }.getOrNull()
            if (decoded != null && decoded.size == PASSPHRASE_BYTE_LENGTH) {
                return@synchronized decoded
            }
        }

        val freshPassphrase = ByteArray(PASSPHRASE_BYTE_LENGTH).also { SecureRandom().nextBytes(it) }
        val encoded = Base64.getEncoder().encodeToString(freshPassphrase)
        val encrypted = sessionStorage.encrypt(encoded, DATABASE_KEY_AAD)
        prefs.edit().putString(KEY_ENCRYPTED_DB_PASSPHRASE, encrypted).apply()
        freshPassphrase
    }

    private companion object {
        const val PREFS_NAME = "bupas_db_key_prefs"
        const val KEY_ENCRYPTED_DB_PASSPHRASE = "encrypted_db_key"
        const val PASSPHRASE_BYTE_LENGTH = 32
        val DATABASE_KEY_AAD = "bupas.room.db.v1:encrypted_db_key".toByteArray(StandardCharsets.UTF_8)
        val KEY_LOCK = Any()
    }
}
