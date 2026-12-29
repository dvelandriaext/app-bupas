package co.com.coexito.bupas.core.security

import co.com.coexito.bupas.domain.shared.BupasUserRole
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class JwtTokenDecoderTest {

    private val decoder = JwtTokenDecoder(Json { ignoreUnknownKeys = true })

    @Test
    fun `decodifica rol EJECUTIVO_COMERCIAL_BUPAS y roles duales en effectiveRoles`() {
        val payloadJson = """
            {
              "sub": "EJECUTIVO01",
              "data": {
                "user": {
                  "name": "Carlos",
                  "lastname": "Rodriguez",
                  "email": "carlos@coexito.com.co",
                  "branchName": "CEDI CALI"
                },
                "systems": [
                  {
                    "systemCode": "CODE_BUPAS",
                    "roles": ["EJECUTIVO_COMERCIAL_BUPAS", "CONDUCTOR_BUPAS"]
                  }
                ]
              }
            }
        """.trimIndent()
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payloadJson.toByteArray(StandardCharsets.UTF_8))
        val fakeJwt = "eyJhbGciOiJIUzI1NiJ9.$encoded.sig"

        val session = decoder.buildUserSession(
            accessToken = fakeJwt,
            refreshToken = "r1",
            ssoAccessToken = null,
            fallbackUsername = "EJECUTIVO01"
        )

        assertEquals(BupasUserRole.EJECUTIVO_COMERCIAL, session.role)
        assertEquals(
            setOf(BupasUserRole.EJECUTIVO_COMERCIAL, BupasUserRole.CONDUCTOR),
            session.effectiveRoles
        )
    }
}
