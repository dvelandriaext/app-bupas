package co.com.coexito.bupas.feature.auth.data.local

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPreferencesMigrationTest {

    @Test
    fun `removes legacy plaintext tokens while retaining the encrypted session value`() = runTest {
        val legacyAccessToken = stringPreferencesKey("session_access_token")
        val encryptedSession = stringPreferencesKey("session_encrypted_blob")
        val preferences = mutablePreferencesOf(
            legacyAccessToken to "plaintext-token",
            encryptedSession to "v1:encrypted-payload"
        )
        val migration = SessionPreferencesMigration()

        assertTrue(migration.shouldMigrate(preferences))
        val migrated = migration.migrate(preferences)

        assertNull(migrated[legacyAccessToken])
        assertEquals("v1:encrypted-payload", migrated[encryptedSession])
    }
}
