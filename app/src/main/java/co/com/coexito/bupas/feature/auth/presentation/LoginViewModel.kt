package co.com.coexito.bupas.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.com.coexito.bupas.feature.auth.domain.model.AuthException
import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.feature.auth.domain.model.TwoFactorChallenge
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.AuthenticateCredentialsUseCase
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.VerifyTwoFactorCodeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authenticateCredentialsUseCase: AuthenticateCredentialsUseCase,
    private val verifyTwoFactorCodeUseCase: VerifyTwoFactorCodeUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _effects = Channel<LoginUiEffect>(Channel.BUFFERED)
    val effects: Flow<LoginUiEffect> = _effects.receiveAsFlow()

    private var countdownJob: Job? = null

    fun onEvent(event: LoginUiEvent) {
        when (event) {
            is LoginUiEvent.OnUsernameChanged -> handleUsernameChanged(event.username)
            is LoginUiEvent.OnPasswordChanged -> handlePasswordChanged(event.password)
            LoginUiEvent.OnSubmitCredentials -> submitCredentials()
            LoginUiEvent.OnDismissModal -> dismissModal()
            is LoginUiEvent.OnOtpCodeChanged -> handleOtpCodeChanged(event.code)
            LoginUiEvent.OnSubmitOtpCode -> submitOtpCode()
            LoginUiEvent.OnBackToCredentials -> returnToCredentialsStep()
            LoginUiEvent.OnForgotPasswordClick -> navigateToRecoverPassword()
            LoginUiEvent.OnMicrosoftLoginClick -> startMicrosoftRedirect()
            LoginUiEvent.OnCancelMicrosoftLogin -> returnToCredentialsStep()
        }
    }

    private fun startMicrosoftRedirect() {
        countdownJob?.cancel()
        _uiState.update { state ->
            state.copy(
                isSubmitting = false,
                authStep = AuthStep.MICROSOFT_REDIRECT
            )
        }
    }

    /**
     * Homologado con `toUpperUsername()` de `BupasFrontend/login.ts` (`maxlength = 30`).
     */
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

    private fun handlePasswordChanged(newValue: String) {
        val normalized = newValue.take(MAX_CREDENTIAL_LENGTH)
        val error = if (normalized.isBlank()) AuthMessages.REQUIRED_FIELD else null
        _uiState.update { state ->
            state.copy(
                password = normalized,
                passwordTouched = true,
                passwordError = error
            )
        }
    }

    private fun submitCredentials() {
        val currentState = _uiState.value
        if (!validateCredentialsLocally(currentState)) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = authenticateCredentialsUseCase(
                username = currentState.username,
                password = currentState.password
            )
            result.fold(
                onSuccess = { challenge -> onLoginSuccess(challenge) },
                onFailure = { throwable -> onCredentialsFailed(throwable) }
            )
        }
    }

    private fun validateCredentialsLocally(state: LoginUiState): Boolean {
        val userBlank = state.username.isBlank()
        val passBlank = state.password.isBlank()
        if (userBlank || passBlank) {
            _uiState.update {
                it.copy(
                    usernameTouched = true,
                    passwordTouched = true,
                    usernameError = if (userBlank) AuthMessages.REQUIRED_FIELD else null,
                    passwordError = if (passBlank) AuthMessages.REQUIRED_FIELD else null
                )
            }
            return false
        }
        return true
    }

    private suspend fun onLoginSuccess(challenge: TwoFactorChallenge) {
        if (!challenge.requiresTwoFactor) {
            countdownJob?.cancel()
            _uiState.update { it.copy(isSubmitting = false) }
            _effects.send(LoginUiEffect.NavigateToOrdersInbox)
            return
        }
        onCredentialsAuthenticated(challenge)
    }

    private fun onCredentialsAuthenticated(challenge: TwoFactorChallenge) {
        _uiState.update { state ->
            state.copy(
                isSubmitting = false,
                maskedEmail = challenge.maskedEmail,
                remainingSeconds = challenge.validityDurationSeconds,
                isOtpExpired = false,
                otpCode = "",
                otpError = null,
                activeModal = AuthAlertModal.EMAIL_CODE_SENT,
                activeModalCustomMessage = challenge.message
            )
        }
    }

    private fun onCredentialsFailed(throwable: Throwable) {
        val customMessage = throwable.message?.takeIf { it.isNotBlank() }
            ?: AuthMessages.INVALID_CREDENTIALS
        _uiState.update { state ->
            state.copy(
                isSubmitting = false,
                activeModal = AuthAlertModal.INVALID_CREDENTIALS,
                activeModalCustomMessage = customMessage
            )
        }
    }

    private fun dismissModal() {
        val currentModal = _uiState.value.activeModal ?: return
        if (currentModal == AuthAlertModal.EMAIL_CODE_SENT) {
            _uiState.update { state ->
                state.copy(
                    activeModal = null,
                    activeModalCustomMessage = null,
                    authStep = AuthStep.TWO_FACTOR
                )
            }
            startTwoFactorCountdown(_uiState.value.remainingSeconds)
        } else {
            _uiState.update {
                it.copy(
                    activeModal = null,
                    activeModalCustomMessage = null
                )
            }
        }
    }

    private fun startTwoFactorCountdown(durationSeconds: Int) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            var secondsLeft = durationSeconds
            while (secondsLeft > 0) {
                delay(ONE_SECOND_MILLIS)
                secondsLeft -= 1
                _uiState.update { state ->
                    val expired = secondsLeft <= 0
                    state.copy(
                        remainingSeconds = secondsLeft,
                        isOtpExpired = expired,
                        otpError = if (expired) AuthMessages.EXPIRED_OTP_CODE else state.otpError
                    )
                }
            }
        }
    }

    private fun handleOtpCodeChanged(newCode: String) {
        val sanitized = newCode.filter { it.isDigit() }
            .take(TwoFactorChallenge.TWO_FACTOR_CODE_LENGTH)
        _uiState.update { state ->
            val preservedError = if (state.isOtpExpired) AuthMessages.EXPIRED_OTP_CODE else null
            state.copy(
                otpCode = sanitized,
                otpError = preservedError
            )
        }
    }

    private fun submitOtpCode() {
        val currentState = _uiState.value
        if (currentState.isOtpExpired || currentState.remainingSeconds <= 0) {
            _uiState.update {
                it.copy(
                    isOtpExpired = true,
                    otpError = AuthMessages.EXPIRED_OTP_CODE
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = verifyTwoFactorCodeUseCase(
                username = currentState.username,
                code = currentState.otpCode,
                isTimerExpired = currentState.isOtpExpired,
                password = currentState.password
            )
            result.fold(
                onSuccess = {
                    countdownJob?.cancel()
                    _uiState.update { it.copy(isSubmitting = false, otpError = null) }
                    _effects.send(LoginUiEffect.NavigateToOrdersInbox)
                },
                onFailure = { throwable ->
                    handleOtpVerificationFailure(throwable)
                }
            )
        }
    }

    private fun handleOtpVerificationFailure(throwable: Throwable) {
        val isExpiredError = throwable is AuthException.ExpiredTwoFactorCode
        val errorMessage = when (throwable) {
            is AuthException -> throwable.message
            else -> AuthMessages.INVALID_OTP_CODE
        }
        if (isExpiredError) {
            countdownJob?.cancel()
        }
        _uiState.update { state ->
            state.copy(
                isSubmitting = false,
                isOtpExpired = state.isOtpExpired || isExpiredError,
                remainingSeconds = if (isExpiredError) 0 else state.remainingSeconds,
                otpError = errorMessage
            )
        }
    }

    private fun returnToCredentialsStep() {
        countdownJob?.cancel()
        _uiState.update { state ->
            state.copy(
                authStep = AuthStep.CREDENTIALS,
                otpCode = "",
                otpError = null,
                isOtpExpired = false,
                remainingSeconds = TwoFactorChallenge.TWO_FACTOR_VALIDITY_SECONDS
            )
        }
    }

    private fun navigateToRecoverPassword() {
        viewModelScope.launch {
            _effects.send(LoginUiEffect.NavigateToRecoverPassword)
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val ONE_SECOND_MILLIS = 1_000L
        const val MAX_CREDENTIAL_LENGTH = 30
    }
}
