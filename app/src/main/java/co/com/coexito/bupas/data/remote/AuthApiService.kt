package co.com.coexito.bupas.data.remote

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Contrato HTTP Retrofit para autenticación contra BupasBackend / Central de Accesos (HU-001),
 * homologado con `AuthService` de `BupasFrontend` y `AuthCdaController` de `BupasBackend`.
 */
interface AuthApiService {

    @POST("v2/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<AuthResponseDto>

    @POST("v2/verify-2fa")
    suspend fun verifyTwoFactor(
        @Body request: VerifyTwoFactorRequestDto
    ): Response<AuthResponseDto>

    @POST("v2/logout")
    suspend fun logout(
        @Body request: LogoutRequestDto
    ): Response<Unit>

    @POST("v2/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequestDto
    ): Response<AuthResponseDto>

    @POST("v2/forgot-password")
    suspend fun requestPasswordRecovery(
        @Body request: PasswordRecoveryRequestDto
    ): Response<PasswordRecoveryResponseDto>

    @POST("v2/reset-password")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequestDto
    ): Response<ResetPasswordResponseDto>
}

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String
)

@Serializable
data class VerifyTwoFactorRequestDto(
    val username: String,
    val password: String,
    val code: String
)

@Serializable
data class AuthResponseDto(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val ssoAccessToken: String? = null,
    val required2FA: Boolean? = null,
    val message: String? = null
)

@Serializable
data class LogoutRequestDto(
    val accessToken: String
)

@Serializable
data class RefreshTokenRequestDto(
    val refreshToken: String
)

@Serializable
data class PasswordRecoveryRequestDto(
    val username: String
)

@Serializable
data class PasswordRecoveryResponseDto(
    val message: String? = null,
    val success: Boolean = true,
    val ldapUrl: String? = null,
    val ldapUser: Boolean = false,
    val isLdapUser: Boolean = false
)

@Serializable
data class ResetPasswordRequestDto(
    val code: String,
    val username: String,
    val newPassword: String
)

@Serializable
data class ResetPasswordResponseDto(
    val message: String? = null,
    val success: Boolean = false
)

@Serializable
data class BackendErrorPayloadDto(
    val code: String? = null,
    val message: String? = null,
    val description: String? = null,
    val errorDetail: String? = null,
    val validationErrors: Map<String, String>? = null
)
