package co.com.coexito.bupas.feature.auth.presentation

import co.com.coexito.bupas.feature.auth.data.local.SessionLocalDataSource
import co.com.coexito.bupas.feature.auth.data.remote.FakeAuthApiService
import co.com.coexito.bupas.feature.auth.data.repository.AuthRepositoryImpl
import co.com.coexito.bupas.feature.auth.domain.model.AuthMessages
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.RequestPasswordRecoveryUseCase
import co.com.coexito.bupas.feature.auth.domain.usecase.auth.ResetPasswordUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecoverPasswordViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: AuthRepositoryImpl
    private lateinit var viewModel: RecoverPasswordViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val sessionDataSource = object : SessionLocalDataSource {
            private val state = MutableStateFlow<UserSession?>(null)
            override val sessionFlow: Flow<UserSession?> = state
            override suspend fun saveSession(session: UserSession) {
                state.value = session
            }
            override suspend fun clearSession() {
                state.value = null
            }
        }
        repository = AuthRepositoryImpl(
            authApiService = FakeAuthApiService(simulatedDelayMs = 0L),
            sessionLocalDataSource = sessionDataSource,
            ioDispatcher = testDispatcher
        )
        viewModel = RecoverPasswordViewModel(
            requestPasswordRecoveryUseCase = RequestPasswordRecoveryUseCase(repository)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `usuario vacio en recuperar contrasena muestra Campo requerido`() {
        viewModel.onEvent(RecoverPasswordUiEvent.OnUsernameChanged(""))

        val state = viewModel.uiState.value
        assertEquals(AuthMessages.REQUIRED_FIELD, state.usernameError)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `solicitar codigo para usuario activo muestra modal de confirmacion`() = runTest {
        viewModel.onEvent(RecoverPasswordUiEvent.OnUsernameChanged("conductor.bupas"))
        viewModel.onEvent(RecoverPasswordUiEvent.OnRequestRecoveryCode)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isModalError)
        assertNotNull(state.modalMessage)
        assertTrue(state.shouldReturnToLoginOnModalDismiss)
    }

    @Test
    fun `flujo completo de recuperacion y resetPassword avanza al paso 2 y actualiza contrasena`() = runTest {
        val fullFlowVm = RecoverPasswordViewModel(
            requestPasswordRecoveryUseCase = RequestPasswordRecoveryUseCase(repository),
            resetPasswordUseCase = ResetPasswordUseCase(repository)
        )

        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnUsernameChanged("conductor.bupas"))
        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnRequestRecoveryCode)
        advanceUntilIdle()

        assertEquals(RecoverPasswordStep.RESET_PASSWORD, fullFlowVm.uiState.value.step)
        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnDismissModal)

        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnVerificationCodeChanged("123456"))
        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnNewPasswordChanged("NuevaClave2026*"))
        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnConfirmPasswordChanged("NuevaClave2026*"))
        assertTrue(fullFlowVm.uiState.value.isResetSubmitEnabled)

        fullFlowVm.onEvent(RecoverPasswordUiEvent.OnSubmitPasswordReset)
        advanceUntilIdle()

        val afterReset = fullFlowVm.uiState.value
        assertFalse(afterReset.isModalError)
        assertEquals(AuthMessages.PASSWORD_UPDATED_SUCCESS, afterReset.modalMessage)
        assertTrue(afterReset.shouldReturnToLoginOnModalDismiss)
    }
}
