package co.com.coexito.bupas.feature.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.components.BupasAlertModal
import co.com.coexito.bupas.core.designsystem.components.BupasPasswordField
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextButton
import co.com.coexito.bupas.core.designsystem.components.BupasTextField
import co.com.coexito.bupas.core.designsystem.components.BupasTopBar
import co.com.coexito.bupas.core.designsystem.components.CoeAuthSplitLayout
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme

@Composable
fun RecoverPasswordRoute(
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecoverPasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RecoverPasswordUiEffect.NavigateBackToLogin -> onBackToLogin()
            }
        }
    }

    RecoverPasswordScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}

@Composable
fun RecoverPasswordScreen(
    uiState: RecoverPasswordUiState,
    onEvent: (RecoverPasswordUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BupasTopBar(
                title = stringResource(R.string.recover_title),
                subtitle = stringResource(R.string.recover_subtitle_brand),
                onBackClick = { onEvent(RecoverPasswordUiEvent.OnBackToLoginClick) }
            )
        }
    ) { innerPadding ->
        CoeAuthSplitLayout(
            title = stringResource(R.string.recover_title),
            subtitle = when (uiState.step) {
                RecoverPasswordStep.REQUEST_CODE ->
                    stringResource(R.string.recover_subtitle_instruction)
                RecoverPasswordStep.RESET_PASSWORD ->
                    stringResource(R.string.recover_step_two_subtitle)
            },
            modifier = Modifier.padding(innerPadding),
            footerContent = {
                Text(
                    text = stringResource(R.string.recover_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        ) {
            when (uiState.step) {
                RecoverPasswordStep.REQUEST_CODE -> RecoverRequestStepSection(
                    uiState = uiState,
                    onEvent = onEvent,
                    onOpenExternalUrl = { url ->
                        if (url.isNotBlank()) {
                            runCatching { uriHandler.openUri(url) }
                        }
                    }
                )
                RecoverPasswordStep.RESET_PASSWORD -> RecoverResetStepSection(
                    uiState = uiState,
                    onEvent = onEvent
                )
            }
        }
    }

    val title = uiState.modalTitle
    val message = uiState.modalMessage
    if (title != null && message != null) {
        BupasAlertModal(
            title = title,
            message = message,
            isError = uiState.isModalError,
            onDismiss = { onEvent(RecoverPasswordUiEvent.OnDismissModal) }
        )
    }
}

@Composable
private fun RecoverRequestStepSection(
    uiState: RecoverPasswordUiState,
    onEvent: (RecoverPasswordUiEvent) -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BupasTextField(
            value = uiState.username,
            onValueChange = { onEvent(RecoverPasswordUiEvent.OnUsernameChanged(it)) },
            label = stringResource(R.string.label_username),
            placeholder = stringResource(R.string.placeholder_username),
            isRequired = true,
            isError = uiState.usernameError != null,
            errorMessage = uiState.usernameError,
            enabled = !uiState.isSubmitting,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null
                )
            }
        )

        Spacer(modifier = Modifier.height(BupasTheme.spacing.xs))

        if (uiState.isLdapUser) {
            Text(
                text = stringResource(R.string.recover_ldap_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (uiState.externalResetUrl.isNotBlank()) {
                BupasSecondaryButton(
                    text = stringResource(R.string.action_external_reset),
                    onClick = { onOpenExternalUrl(uiState.externalResetUrl) }
                )
            }
        } else {
            BupasPrimaryButton(
                text = stringResource(R.string.action_request_code),
                enabled = uiState.isSubmitEnabled,
                isLoading = uiState.isSubmitting,
                onClick = { onEvent(RecoverPasswordUiEvent.OnRequestRecoveryCode) }
            )
        }

        BupasTextButton(
            text = stringResource(R.string.action_back_to_login),
            onClick = { onEvent(RecoverPasswordUiEvent.OnBackToLoginClick) },
            enabled = !uiState.isSubmitting,
            underlined = false
        )
    }
}

@Composable
private fun RecoverResetStepSection(
    uiState: RecoverPasswordUiState,
    onEvent: (RecoverPasswordUiEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BupasTextField(
            value = uiState.verificationCode,
            onValueChange = { onEvent(RecoverPasswordUiEvent.OnVerificationCodeChanged(it)) },
            label = stringResource(R.string.label_otp_code),
            placeholder = "000000",
            isRequired = true,
            isError = uiState.verificationCodeError != null,
            errorMessage = uiState.verificationCodeError,
            enabled = !uiState.isSubmitting,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.MarkEmailRead,
                    contentDescription = null
                )
            }
        )

        BupasPasswordField(
            value = uiState.newPassword,
            onValueChange = { onEvent(RecoverPasswordUiEvent.OnNewPasswordChanged(it)) },
            label = stringResource(R.string.label_new_password),
            isRequired = true,
            isError = uiState.newPasswordError != null,
            errorMessage = uiState.newPasswordError,
            enabled = !uiState.isSubmitting,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null
                )
            }
        )

        BupasPasswordField(
            value = uiState.confirmPassword,
            onValueChange = { onEvent(RecoverPasswordUiEvent.OnConfirmPasswordChanged(it)) },
            label = stringResource(R.string.label_confirm_password),
            isRequired = true,
            isError = uiState.confirmPasswordError != null,
            errorMessage = uiState.confirmPasswordError,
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
            text = stringResource(R.string.action_update_password),
            enabled = uiState.isResetSubmitEnabled,
            isLoading = uiState.isSubmitting,
            onClick = { onEvent(RecoverPasswordUiEvent.OnSubmitPasswordReset) }
        )

        BupasTextButton(
            text = stringResource(R.string.action_back_to_login),
            onClick = { onEvent(RecoverPasswordUiEvent.OnBackToLoginClick) },
            enabled = !uiState.isSubmitting,
            underlined = false
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecoverPasswordScreenPreview() {
    BupasTheme {
        RecoverPasswordScreen(
            uiState = RecoverPasswordUiState(
                username = "",
                usernameTouched = true,
                usernameError = "Campo requerido"
            ),
            onEvent = {}
        )
    }
}
