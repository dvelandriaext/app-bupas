package co.com.coexito.bupas.feature.auth.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.com.coexito.bupas.core.security.JwtTokenDecoder
import co.com.coexito.bupas.core.security.SessionStorage
import co.com.coexito.bupas.core.security.SessionTokenProvider
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.domain.shared.UserSessionProvider
import co.com.coexito.bupas.domain.shared.SessionInvalidator
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Fuente de datos local para persistir y destruir de forma segura la sesión autenticada (HU-001).
 */
interface SessionLocalDataSource : UserSessionProvider, SessionInvalidator {
    suspend fun saveSession(session: UserSession)
}

@Singleton
class DataStoreSessionLocalDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val sessionStorage: SessionStorage,
    private val sessionTokenProvider: SessionTokenProvider,
    private val jwtTokenDecoder: JwtTokenDecoder,
    private val json: Json
) : SessionLocalDataSource {

    override val sessionFlow: Flow<UserSession?> = dataStore.data.map { prefs ->
        val encryptedSession = prefs[KEY_ENCRYPTED_SESSION]
        if (encryptedSession == null) {
            sessionTokenProvider.updateAccessToken(null)
            return@map null
        }

        val session = runCatching {
            val decrypted = sessionStorage.decrypt(encryptedSession, SESSION_AAD)
            json.decodeFromString<StoredSession>(decrypted).toDomain()
        }.getOrNull()

        if (session == null || jwtTokenDecoder.isTokenExpired(session.accessToken)) {
            sessionTokenProvider.updateAccessToken(null)
            dataStore.edit { mutablePrefs ->
                mutablePrefs.remove(KEY_ENCRYPTED_SESSION)
                SessionPreferencesMigration.removeLegacySessionKeys(mutablePrefs)
            }
            return@map null
        }

        session.also { sessionTokenProvider.updateAccessToken(it.accessToken) }
    }

    override suspend fun saveSession(session: UserSession) {
        dataStore.edit { prefs ->
            SessionPreferencesMigration.removeLegacySessionKeys(prefs)
            prefs[KEY_ENCRYPTED_SESSION] = sessionStorage.encrypt(
                plainText = json.encodeToString(session.toStored()),
                associatedData = SESSION_AAD
            )
        }
        sessionTokenProvider.updateAccessToken(session.accessToken)
    }

    override suspend fun clearSession() {
        sessionTokenProvider.updateAccessToken(null)
        dataStore.edit { prefs ->
            prefs.remove(KEY_ENCRYPTED_SESSION)
            SessionPreferencesMigration.removeLegacySessionKeys(prefs)
        }
    }

    private fun UserSession.toStored(): StoredSession = StoredSession(
        userId = userId,
        username = username,
        fullName = fullName,
        email = email,
        role = role.name,
        cedi = cedi,
        accessToken = accessToken,
        isTwoFactorVerified = isTwoFactorVerified,
        refreshToken = refreshToken,
        ssoAccessToken = ssoAccessToken,
        effectiveRoles = effectiveRoles.map(BupasUserRole::name)
    )

    @Serializable
    private data class StoredSession(
        val userId: String,
        val username: String,
        val fullName: String,
        val email: String,
        val role: String,
        val cedi: String,
        val accessToken: String,
        val isTwoFactorVerified: Boolean,
        val refreshToken: String,
        val ssoAccessToken: String,
        val effectiveRoles: List<String>
    ) {
        fun toDomain(): UserSession {
            val resolvedRole = BupasUserRole.valueOf(role)
            val resolvedRoles = effectiveRoles.map(BupasUserRole::valueOf).toSet()
            return UserSession(
                userId = userId,
                username = username,
                fullName = fullName,
                email = email,
                role = resolvedRole,
                cedi = cedi,
                accessToken = accessToken,
                isTwoFactorVerified = isTwoFactorVerified,
                refreshToken = refreshToken,
                ssoAccessToken = ssoAccessToken,
                effectiveRoles = resolvedRoles
            )
        }
    }

    private companion object {
        val KEY_ENCRYPTED_SESSION = stringPreferencesKey("session_encrypted_blob")
        val SESSION_AAD = "bupas.session.v1:session_encrypted_blob".toByteArray(StandardCharsets.UTF_8)
    }
}
