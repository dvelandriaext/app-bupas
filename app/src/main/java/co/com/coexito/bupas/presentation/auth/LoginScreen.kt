package co.com.coexito.bupas.presentation.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.components.BupasAlertModal
import co.com.coexito.bupas.core.designsystem.components.BupasOtpField
import co.com.coexito.bupas.core.designsystem.components.BupasPasswordField
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.components.BupasThemeModeSelector
import co.com.coexito.bupas.core.designsystem.components.CoeAuthSplitLayout
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.core.designsystem.theme.ThemeMode
import co.com.coexito.bupas.core.navigation.BupasTransitions

@Composable
fun LoginRoute(
    onLoginSuccess: () -> Unit,
    onNavigateToRecoverPassword: () -> Unit,
    modifier: Modifier = Modifier,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LoginUiEffect.NavigateToOrdersInbox -> onLoginSuccess()
                LoginUiEffect.NavigateToRecoverPassword -> onNavigateToRecoverPassword()
            }
        }
    }

    LoginScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        themeMode = themeMode,
        onThemeModeSelected = onThemeModeSelected
    )
}

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onEvent: (LoginUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {}
) {
    val cardTitle = when (uiState.authStep) {
        AuthStep.CREDENTIALS -> stringResource(R.string.login_title_credentials)
        AuthStep.TWO_FACTOR -> stringResource(R.string.login_title_two_factor)
    }
    val cardSubtitle = when (uiState.authStep) {
        AuthStep.CREDENTIALS -> stringResource(R.string.login_subtitle_credentials)
        AuthStep.TWO_FACTOR -> if (uiState.maskedEmail.isNotBlank()) {
            stringResource(R.string.login_subtitle_otp_sent, uiState.maskedEmail)
        } else {
            stringResource(R.string.login_subtitle_otp_instruction)
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        CoeAuthSplitLayout(
            title = cardTitle,
            subtitle = cardSubtitle,
            modifier = Modifier.padding(innerPadding),
            footerContent = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
                ) {
                    BupasThemeModeSelector(
                        selectedMode = themeMode,
                        onModeSelected = onThemeModeSelected
                    )
                }
            }
        ) {
            AnimatedContent(
                targetState = uiState.authStep,
                transitionSpec = {
                    val isForward = targetState == AuthStep.TWO_FACTOR &&
                        initialState == AuthStep.CREDENTIALS
                    BupasTransitions.stepTransition(isForward = isForward)
                },
                label = "AuthStepTransition"
            ) { step ->
                when (step) {
                    AuthStep.CREDENTIALS -> CredentialsFormSection(
                        uiState = uiState,
                        onEvent = onEvent
                    )
                    AuthStep.TWO_FACTOR -> TwoFactorVerificationSection(
                        uiState = uiState,
                        onEvent = onEvent
                    )
                }
            }
        }
    }

    uiState.activeModal?.let { modal ->
        BupasAlertModal(
            title = stringResource(modal.titleRes),
            message = uiState.resolvedModalMessage ?: modal.message,
            isError = modal.isError,
            onDismiss = { onEvent(LoginUiEvent.OnDismissModal) }
        )
    }
}

@Composable
private fun CredentialsFormSection(
    uiState: LoginUiState,
    onEvent: (LoginUiEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BupasTextField(
            value = uiState.username,
            onValueChange = { onEvent(LoginUiEvent.OnUsernameChanged(it)) },
            label = stringResource(R.string.label_username),
            placeholder = stringResource(R.string.placeholder_username),
            isRequired = true,
            isError = uiState.usernameError != null,
            errorMessage = uiState.usernameError,
            enabled = !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next
            ),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null
                )
            }
        )

        BupasPasswordField(
            value = uiState.password,
            onValueChange = { onEvent(LoginUiEvent.OnPasswordChanged(it)) },
            label = stringResource(R.string.label_password),
            isRequired = true,
            isError = uiState.passwordError != null,
            errorMessage = uiState.passwordError,
            enabled = !uiState.isSubmitting,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null
                )
            }
        )

        Spacer(modifier = Modifier.height(BupasTheme.spacing.xs))

        BupasPrimaryButton(
            text = stringResource(R.string.action_login),
            enabled = uiState.isLoginButtonEnabled,
            isLoading = uiState.isSubmitting,
            onClick = { onEvent(LoginUiEvent.OnSubmitCredentials) }
        )

        BupasTextButton(
            text = stringResource(R.string.action_forgot_password),
            onClick = { onEvent(LoginUiEvent.OnForgotPasswordClick) },
            enabled = !uiState.isSubmitting,
            underlined = false,
            leadingIcon = Icons.Default.Key
        )
    }
}

@Composable
private fun TwoFactorVerificationSection(
    uiState: LoginUiState,
    onEvent: (LoginUiEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BupasOtpField(
            code = uiState.otpCode,
            onCodeChange = { onEvent(LoginUiEvent.OnOtpCodeChanged(it)) },
            remainingSeconds = uiState.remainingSeconds,
            isError = uiState.otpError != null,
            errorMessage = uiState.otpError,
            enabled = !uiState.isOtpExpired && !uiState.isSubmitting,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.MarkEmailRead,
                    contentDescription = null
                )
            }
        )

        Spacer(modifier = Modifier.height(BupasTheme.spacing.xs))

        BupasPrimaryButton(
            text = stringResource(R.string.action_verify),
            enabled = uiState.isVerifyButtonEnabled,
            isLoading = uiState.isSubmitting,
            onClick = { onEvent(LoginUiEvent.OnSubmitOtpCode) }
        )

        BupasTextButton(
            text = stringResource(R.string.action_back_to_login),
            onClick = { onEvent(LoginUiEvent.OnBackToCredentials) },
            enabled = !uiState.isSubmitting,
            underlined = false
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenCredentialsPreview() {
    BupasTheme {
        LoginScreen(
            uiState = LoginUiState(
                username = "",
                usernameTouched = true,
                usernameError = "Campo requerido"
            ),
            onEvent = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenTwoFactorPreview() {
    BupasTheme {
        LoginScreen(
            uiState = LoginUiState(
                authStep = AuthStep.TWO_FACTOR,
                maskedEmail = "con***@coexito.com.co",
                otpCode = "999999",
                otpError = "Código de verificación incorrecto",
                remainingSeconds = 142
            ),
            onEvent = {}
        )
    }
}
