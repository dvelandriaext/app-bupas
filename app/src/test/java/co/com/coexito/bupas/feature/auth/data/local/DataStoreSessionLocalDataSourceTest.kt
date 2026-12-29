package co.com.coexito.bupas.feature.auth.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.com.coexito.bupas.core.security.JwtTokenDecoder
import co.com.coexito.bupas.core.security.SessionStorage
import co.com.coexito.bupas.core.security.SessionTokenProvider
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.UserSession
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSessionLocalDataSourceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun createDataSource(
        storage: SessionStorage = JvmAesGcmSessionStorage(),
        tokenProvider: SessionTokenProvider = SessionTokenProvider(),
        prefsFile: File = tempFolder.newFile("bupas_test_session.preferences_pb")
    ): Pair<DataStoreSessionLocalDataSource, File> {
        val dataStore = PreferenceDataStoreFactory.create(
            migrations = listOf(SessionPreferencesMigration()),
            produceFile = { prefsFile }
        )
        val dataSource = DataStoreSessionLocalDataSource(
            dataStore = dataStore,
            sessionStorage = storage,
            sessionTokenProvider = tokenProvider,
            jwtTokenDecoder = JwtTokenDecoder(json),
            json = json
        )
        return dataSource to prefsFile
    }

    @Test
    fun `guardar y leer sesion realiza round trip y no deja secretos en claro en disco`() = runTest {
        val tokenProvider = SessionTokenProvider()
        val (dataSource, prefsFile) = createDataSource(tokenProvider = tokenProvider)
        val futureExpSeconds = (System.currentTimeMillis() / 1_000L) + 3_600L
        val jwt = buildJwtWithExp(futureExpSeconds)
        val session = UserSession(
            userId = "usr-100",
            username = "CONDUCTOR1",
            fullName = "Juan Perez",
            email = "juan.perez@coexito.com.co",
            role = BupasUserRole.CONDUCTOR,
            cedi = "CEDI BOGOTA",
            accessToken = jwt,
            isTwoFactorVerified = true,
            refreshToken = "refresh-secret-999",
            ssoAccessToken = "sso-secret-888",
            effectiveRoles = setOf(BupasUserRole.CONDUCTOR)
        )

        dataSource.saveSession(session)

        val restored = dataSource.sessionFlow.first()
        assertEquals(session, restored)
        assertEquals(jwt, tokenProvider.currentAccessToken())

        val rawDiskText = prefsFile.readBytes().toString(StandardCharsets.UTF_8)
        assertFalse(rawDiskText.contains(jwt))
        assertFalse(rawDiskText.contains("refresh-secret-999"))
        assertFalse(rawDiskText.contains("sso-secret-888"))
        assertFalse(rawDiskText.contains("juan.perez@coexito.com.co"))
    }

    @Test
    fun `clearSession elimina la sesion persistida y limpia el token en memoria`() = runTest {
        val tokenProvider = SessionTokenProvider()
        val (dataSource, prefsFile) = createDataSource(tokenProvider = tokenProvider)
        val futureExpSeconds = (System.currentTimeMillis() / 1_000L) + 3_600L
        val session = UserSession(
            userId = "usr-101",
            username = "CONDUCTOR2",
            fullName = "Ana Gomez",
            email = "ana.gomez@coexito.com.co",
            role = BupasUserRole.CONDUCTOR,
            cedi = "CEDI CALI",
            accessToken = buildJwtWithExp(futureExpSeconds),
            isTwoFactorVerified = true
        )

        dataSource.saveSession(session)
        dataSource.clearSession()

        assertNull(dataSource.sessionFlow.first())
        assertNull(tokenProvider.currentAccessToken())
        val rawDiskText = prefsFile.readBytes().toString(StandardCharsets.UTF_8)
        assertFalse(rawDiskText.contains("session_encrypted_blob"))
    }

    @Test
    fun `sesion corrupta o con AAD invalido se limpia y retorna null sin lanzar excepcion`() = runTest {
        val prefsFile = tempFolder.newFile("bupas_corrupt_session.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("session_encrypted_blob")] = "v1:AAAA_CORRUPTED_CIPHERTEXT_PAYLOAD_AAAA"
        }

        val tokenProvider = SessionTokenProvider().apply { updateAccessToken("stale-token") }
        val dataSource = DataStoreSessionLocalDataSource(
            dataStore = dataStore,
            sessionStorage = JvmAesGcmSessionStorage(),
            sessionTokenProvider = tokenProvider,
            jwtTokenDecoder = JwtTokenDecoder(json),
            json = json
        )

        assertNull(dataSource.sessionFlow.first())
        assertNull(tokenProvider.currentAccessToken())
    }

    @Test
    fun `sesion con JWT expirado se descarta y se limpia de disco`() = runTest {
        val tokenProvider = SessionTokenProvider()
        val (dataSource, _) = createDataSource(tokenProvider = tokenProvider)
        val expiredExpSeconds = (System.currentTimeMillis() / 1_000L) - 120L
        val expiredSession = UserSession(
            userId = "usr-102",
            username = "CONDUCTOR3",
            fullName = "Carlos Ruiz",
            email = "carlos.ruiz@coexito.com.co",
            role = BupasUserRole.CONDUCTOR,
            cedi = "CEDI MEDELLIN",
            accessToken = buildJwtWithExp(expiredExpSeconds),
            isTwoFactorVerified = true
        )

        dataSource.saveSession(expiredSession)

        assertNull(dataSource.sessionFlow.first())
        assertNull(tokenProvider.currentAccessToken())
    }

    private fun buildJwtWithExp(expEpochSeconds: Long): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(StandardCharsets.UTF_8))
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"CONDUCTOR1","exp":$expEpochSeconds}""".toByteArray(StandardCharsets.UTF_8))
        return "$header.$payload.signature"
    }

    private class JvmAesGcmSessionStorage : SessionStorage {
        private val secretKey: SecretKey = KeyGenerator.getInstance("AES").apply {
            init(256)
        }.generateKey()

        override fun encrypt(plainText: String, associatedData: ByteArray): String {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            cipher.updateAAD(associatedData)
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val payload = ByteBuffer.allocate(cipher.iv.size + encrypted.size)
                .put(cipher.iv)
                .put(encrypted)
                .array()
            return "v1:" + Base64.getEncoder().encodeToString(payload)
        }

        override fun decrypt(cipherText: String, associatedData: ByteArray): String {
            require(cipherText.startsWith("v1:"))
            val payload = Base64.getDecoder().decode(cipherText.removePrefix("v1:"))
            val buffer = ByteBuffer.wrap(payload)
            val iv = ByteArray(12).also(buffer::get)
            val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            cipher.updateAAD(associatedData)
            return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        }
    }
}
