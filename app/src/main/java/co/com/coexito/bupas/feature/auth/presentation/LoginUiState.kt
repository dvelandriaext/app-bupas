package co.com.coexito.bupas.feature.auth.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import co.com.coexito.bupas.R
import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge

enum class AuthStep {
    CREDENTIALS,
    TWO_FACTOR,
    MICROSOFT_REDIRECT
}

enum class AuthAlertModal(
    @StringRes val titleRes: Int,
    val message: String,
    val isError: Boolean
) {
    INVALID_CREDENTIALS(
        titleRes = R.string.login_invalid_credentials_title,
        message = AuthMessages.INVALID_CREDENTIALS,
        isError = true
    ),
    EMAIL_CODE_SENT(
        titleRes = R.string.login_otp_dialog_title,
        message = AuthMessages.EMAIL_CODE_SENT,
        isError = false
    )
}

@Immutable
data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val usernameTouched: Boolean = false,
    val passwordTouched: Boolean = false,
    val usernameError: String? = null,
    val passwordError: String? = null,
    val isSubmitting: Boolean = false,
    val authStep: AuthStep = AuthStep.CREDENTIALS,
    val maskedEmail: String = "",
    val otpCode: String = "",
    val otpError: String? = null,
    val remainingSeconds: Int = TwoFactorChallenge.TWO_FACTOR_VALIDITY_SECONDS,
    val isOtpExpired: Boolean = false,
    val activeModal: AuthAlertModal? = null,
    val activeModalCustomMessage: String? = null
) {
    val isLoginButtonEnabled: Boolean
        get() = username.isNotBlank() && password.isNotBlank() && !isSubmitting

    val isVerifyButtonEnabled: Boolean
        get() = otpCode.length == TwoFactorChallenge.TWO_FACTOR_CODE_LENGTH &&
            !isOtpExpired &&
            !isSubmitting

    val resolvedModalMessage: String?
        get() = activeModalCustomMessage?.takeIf { it.isNotBlank() } ?: activeModal?.message
}

sealed interface LoginUiEvent {
    data class OnUsernameChanged(val username: String) : LoginUiEvent
    data class OnPasswordChanged(val password: String) : LoginUiEvent
    data object OnSubmitCredentials : LoginUiEvent
    data object OnDismissModal : LoginUiEvent
    data class OnOtpCodeChanged(val code: String) : LoginUiEvent
    data object OnSubmitOtpCode : LoginUiEvent
    data object OnBackToCredentials : LoginUiEvent
    data object OnForgotPasswordClick : LoginUiEvent
    data object OnMicrosoftLoginClick : LoginUiEvent
    data object OnCancelMicrosoftLogin : LoginUiEvent
}

sealed interface LoginUiEffect {
    data object NavigateToOrdersInbox : LoginUiEffect
    data object NavigateToRecoverPassword : LoginUiEffect
}
