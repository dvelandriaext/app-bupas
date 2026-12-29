package co.com.coexito.bupas.feature.auth.presentation

import androidx.compose.runtime.Immutable

enum class RecoverPasswordStep {
    REQUEST_CODE,
    RESET_PASSWORD
}

@Immutable
data class RecoverPasswordUiState(
    val username: String = "",
    val usernameTouched: Boolean = false,
    val usernameError: String? = null,
    val step: RecoverPasswordStep = RecoverPasswordStep.REQUEST_CODE,
    val isLdapUser: Boolean = false,
    val externalResetUrl: String = "",
    val verificationCode: String = "",
    val verificationCodeError: String? = null,
    val newPassword: String = "",
    val newPasswordError: String? = null,
    val confirmPassword: String = "",
    val confirmPasswordError: String? = null,
    val isSubmitting: Boolean = false,
    val modalTitle: String? = null,
    val modalMessage: String? = null,
    val isModalError: Boolean = false,
    val shouldReturnToLoginOnModalDismiss: Boolean = false
) {
    val isSubmitEnabled: Boolean
        get() = username.isNotBlank() && !isSubmitting

    val isResetSubmitEnabled: Boolean
        get() = verificationCode.isNotBlank() &&
            newPassword.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            newPassword == confirmPassword &&
            !isSubmitting
}

sealed interface RecoverPasswordUiEvent {
    data class OnUsernameChanged(val username: String) : RecoverPasswordUiEvent
    data object OnRequestRecoveryCode : RecoverPasswordUiEvent
    data class OnVerificationCodeChanged(val code: String) : RecoverPasswordUiEvent
    data class OnNewPasswordChanged(val password: String) : RecoverPasswordUiEvent
    data class OnConfirmPasswordChanged(val password: String) : RecoverPasswordUiEvent
    data object OnSubmitPasswordReset : RecoverPasswordUiEvent
    data object OnDismissModal : RecoverPasswordUiEvent
    data object OnBackToLoginClick : RecoverPasswordUiEvent
}

sealed interface RecoverPasswordUiEffect {
    data object NavigateBackToLogin : RecoverPasswordUiEffect
}
