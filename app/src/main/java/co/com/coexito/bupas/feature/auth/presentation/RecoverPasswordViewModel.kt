package co.com.coexito.bupas.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.RequestPasswordRecoveryUseCase
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.ResetPasswordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class RecoverPasswordViewModel(
    private val requestPasswordRecoveryUseCase: RequestPasswordRecoveryUseCase
) : ViewModel() {

    private var resetPasswordUseCase: ResetPasswordUseCase? = null

    @Inject
    constructor(
        requestPasswordRecoveryUseCase: RequestPasswordRecoveryUseCase,
        resetPasswordUseCase: ResetPasswordUseCase
    ) : this(requestPasswordRecoveryUseCase) {
        this.resetPasswordUseCase = resetPasswordUseCase
    }

    private val _uiState = MutableStateFlow(RecoverPasswordUiState())
    val uiState: StateFlow<RecoverPasswordUiState> = _uiState.asStateFlow()

    private val _effects = Channel<RecoverPasswordUiEffect>(Channel.BUFFERED)
    val effects: Flow<RecoverPasswordUiEffect> = _effects.receiveAsFlow()

    fun onEvent(event: RecoverPasswordUiEvent) {
        when (event) {
            is RecoverPasswordUiEvent.OnUsernameChanged -> handleUsernameChanged(event.username)
            RecoverPasswordUiEvent.OnRequestRecoveryCode -> submitRecoveryRequest()
            is RecoverPasswordUiEvent.OnVerificationCodeChanged ->
                handleVerificationCodeChanged(event.code)
            is RecoverPasswordUiEvent.OnNewPasswordChanged ->
                handleNewPasswordChanged(event.password)
            is RecoverPasswordUiEvent.OnConfirmPasswordChanged ->
                handleConfirmPasswordChanged(event.password)
            RecoverPasswordUiEvent.OnSubmitPasswordReset -> submitPasswordReset()
            RecoverPasswordUiEvent.OnDismissModal -> handleModalDismiss()
            RecoverPasswordUiEvent.OnBackToLoginClick -> navigateBackToLogin()
        }
    }

    private fun handleUsernameChanged(newValue: String) {
        val normalized = newValue.take(MAX_CREDENTIAL_LENGTH).uppercase()
        val error = if (normalized.isBlank()) AuthMessages.REQUIRED_FIELD else null
        _uiState.update { state ->
            state.copy(
                username = normalized,
                usernameTouched = true,
                usernameError = error
            )
        }
    }

    private fun handleVerificationCodeChanged(newCode: String) {
        val sanitized = newCode.trim().take(MAX_OTP_LENGTH)
        val error = if (sanitized.isBlank()) AuthMessages.REQUIRED_FIELD else null
        _uiState.update { state ->
            state.copy(
                verificationCode = sanitized,
                verificationCodeError = error
            )
        }
    }

    private fun handleNewPasswordChanged(newPassword: String) {
        val normalized = newPassword.take(MAX_CREDENTIAL_LENGTH)
        val error = if (normalized.isBlank()) AuthMessages.REQUIRED_FIELD else null
        _uiState.update { state ->
            val confirmErr = if (
                state.confirmPassword.isNotBlank() &&
                normalized != state.confirmPassword
            ) {
                AuthMessages.PASSWORD_MISMATCH
            } else {
                null
            }
            state.copy(
                newPassword = normalized,
                newPasswordError = error,
                confirmPasswordError = confirmErr
            )
        }
    }

    private fun handleConfirmPasswordChanged(confirmPassword: String) {
        val normalized = confirmPassword.take(MAX_CREDENTIAL_LENGTH)
        val error = when {
            normalized.isBlank() -> AuthMessages.REQUIRED_FIELD
            normalized != _uiState.value.newPassword -> AuthMessages.PASSWORD_MISMATCH
            else -> null
        }
        _uiState.update { state ->
            state.copy(
                confirmPassword = normalized,
                confirmPasswordError = error
            )
        }
    }

    private fun submitRecoveryRequest() {
        val currentUsername = _uiState.value.username
        if (currentUsername.isBlank()) {
            _uiState.update {
                it.copy(
                    usernameTouched = true,
                    usernameError = AuthMessages.REQUIRED_FIELD
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = requestPasswordRecoveryUseCase.executeDetail(currentUsername)
            result.fold(
                onSuccess = { recoveryResult ->
                    val canAdvanceToStep2 = recoveryResult.success &&
                        !recoveryResult.isLdapUser &&
                        resetPasswordUseCase != null
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isLdapUser = recoveryResult.isLdapUser,
                            externalResetUrl = recoveryResult.ldapUrl,
                            step = if (canAdvanceToStep2) {
                                RecoverPasswordStep.RESET_PASSWORD
                            } else {
                                RecoverPasswordStep.REQUEST_CODE
                            },
                            modalTitle = "Recuperación de Contraseña",
                            modalMessage = recoveryResult.message,
                            isModalError = !recoveryResult.success,
                            shouldReturnToLoginOnModalDismiss = !canAdvanceToStep2 && recoveryResult.success
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            modalTitle = "Usuario No Encontrado",
                            modalMessage = throwable.message ?: AuthMessages.INVALID_CREDENTIALS,
                            isModalError = true,
                            shouldReturnToLoginOnModalDismiss = false
                        )
                    }
                }
            )
        }
    }

    private fun submitPasswordReset() {
        val state = _uiState.value
        val useCase = resetPasswordUseCase ?: return
        if (!state.isResetSubmitEnabled) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = useCase(
                username = state.username,
                code = state.verificationCode,
                newPassword = state.newPassword,
                confirmPassword = state.confirmPassword
            )
            result.fold(
                onSuccess = { message ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            modalTitle = "Contraseña actualizada",
                            modalMessage = message,
                            isModalError = false,
                            shouldReturnToLoginOnModalDismiss = true
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            modalTitle = "Error al actualizar contraseña",
                            modalMessage = throwable.message ?: AuthMessages.INVALID_OTP_CODE,
                            isModalError = true,
                            shouldReturnToLoginOnModalDismiss = false
                        )
                    }
                }
            )
        }
    }

    private fun handleModalDismiss() {
        val shouldReturn = _uiState.value.shouldReturnToLoginOnModalDismiss
        _uiState.update {
            it.copy(
                modalTitle = null,
                modalMessage = null,
                isModalError = false,
                shouldReturnToLoginOnModalDismiss = false
            )
        }
        if (shouldReturn) {
            navigateBackToLogin()
        }
    }

    private fun navigateBackToLogin() {
        viewModelScope.launch {
            _effects.send(RecoverPasswordUiEffect.NavigateBackToLogin)
        }
    }

    private companion object {
        const val MAX_CREDENTIAL_LENGTH = 30
        const val MAX_OTP_LENGTH = 6
    }
}
