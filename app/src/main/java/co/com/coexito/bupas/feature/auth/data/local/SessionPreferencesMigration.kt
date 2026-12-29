package co.com.coexito.bupas.feature.auth.data.local

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences

class SessionPreferencesMigration : DataMigration<Preferences> {

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData.asMap().keys.any { it.name in LEGACY_SESSION_KEYS }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val migrated = currentData.toMutablePreferences()
        removeLegacySessionKeys(migrated)
        return migrated.toPreferences()
    }

    override suspend fun cleanUp() = Unit

    companion object {
        private val LEGACY_SESSION_KEYS = setOf(
            "session_user_id",
            "session_username",
            "session_full_name",
            "session_email",
            "session_role",
            "session_cedi",
            "session_access_token",
            "session_refresh_token",
            "session_sso_access_token",
            "session_is_2fa_verified",
            "session_effective_roles"
        )

        fun removeLegacySessionKeys(preferences: MutablePreferences) {
            preferences.asMap().keys
                .filter { it.name in LEGACY_SESSION_KEYS }
                .forEach { key -> preferences.remove(key) }
        }
    }
}
