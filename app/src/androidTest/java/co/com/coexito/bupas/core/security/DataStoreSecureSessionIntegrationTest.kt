package co.com.coexito.bupas.core.security

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.auth.data.local.DataStoreSessionLocalDataSource
import co.com.coexito.bupas.feature.auth.data.local.SessionPreferencesMigration
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataStoreSecureSessionIntegrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val testPrefsFile = File(context.filesDir, "datastore/test_secure_session.preferences_pb")

    @After
    fun tearDown() {
        testPrefsFile.delete()
    }

    @Test
    fun persistsEncryptedSessionWithAndroidKeyStoreAndClearsCleanly() = runBlocking {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
        }
        val dataStore = PreferenceDataStoreFactory.create(
            migrations = listOf(SessionPreferencesMigration()),
            produceFile = { testPrefsFile }
        )
        val tokenProvider = SessionTokenProvider()
        val dataSource = DataStoreSessionLocalDataSource(
            dataStore = dataStore,
            sessionStorage = SecureSessionStorage(),
            sessionTokenProvider = tokenProvider,
            jwtTokenDecoder = JwtTokenDecoder(json),
            json = json
        )

        val futureExp = (System.currentTimeMillis() / 1_000L) + 3_600L
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(StandardCharsets.UTF_8))
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"DRIVER_TEST","exp":$futureExp}""".toByteArray(StandardCharsets.UTF_8))
        val jwt = "$header.$payload.sig"

        val session = UserSession(
            userId = "usr-android-1",
            username = "DRIVER_TEST",
            fullName = "Conductor Prueba",
            email = "driver.test@coexito.com.co",
            role = BupasUserRole.CONDUCTOR,
            cedi = "CEDI BOGOTA",
            accessToken = jwt,
            isTwoFactorVerified = true,
            refreshToken = "refresh-android-secret",
            ssoAccessToken = "sso-android-secret"
        )

        dataSource.saveSession(session)

        assertEquals(session, dataSource.sessionFlow.first())
        assertEquals(jwt, tokenProvider.currentAccessToken())

        val diskContents = testPrefsFile.readBytes().toString(StandardCharsets.UTF_8)
        assertFalse(diskContents.contains(jwt))
        assertFalse(diskContents.contains("refresh-android-secret"))
        assertFalse(diskContents.contains("sso-android-secret"))
        assertFalse(diskContents.contains("driver.test@coexito.com.co"))

        dataSource.clearSession()
        assertNull(dataSource.sessionFlow.first())
        assertNull(tokenProvider.currentAccessToken())
    }
}
