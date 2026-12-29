package co.com.coexito.bupas.feature.ordercreation.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.core.designsystem.components.BupasNeutralButton
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasStepIndicator
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import java.util.Locale

@Composable
fun CreateOrderWizardRoute(
    cedi: String,
    onBackClick: () -> Unit,
    onFinished: () -> Unit,
    onNavigateToSyncCenter: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CreateOrderWizardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CreateOrderWizardScreen(
        cedi = cedi,
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onFinished = onFinished,
        onNavigateToSyncCenter = onNavigateToSyncCenter,
        modifier = modifier
    )
}

/**
 * Asistente online de Creación de Orden fiel a `Mayoristas-Coexito-mockups-v2.pdf`
 * (SPEC-003 · Láminas 10–19).
 */
@Composable
fun CreateOrderWizardScreen(
    cedi: String,
    uiState: CreateOrderWizardUiState,
    onEvent: (CreateOrderWizardUiEvent) -> Unit,
    onBackClick: () -> Unit,
    onFinished: () -> Unit,
    onNavigateToSyncCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showStepper = uiState.step in setOf(
        CreateOrderWizardStep.CUSTOMER_SEARCH,
        CreateOrderWizardStep.ADDRESS_SELECTION,
        CreateOrderWizardStep.ARTICLES,
        CreateOrderWizardStep.CONFIRMATION
    )
    val isBusy = uiState.isLoadingInitial ||
        uiState.isLoadingCustomerDetail ||
        uiState.isLoadingArticles ||
        uiState.isSubmittingOrder

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            WizardTopBar(
                step = uiState.step,
                onBackClick = {
                    if (uiState.step == CreateOrderWizardStep.CUSTOMER_SEARCH ||
                        uiState.step == CreateOrderWizardStep.ORDER_CREATED
                    ) {
                        onBackClick()
                    } else {
                        onEvent(CreateOrderWizardUiEvent.OnBackStep)
                    }
                },
                onCloseClick = onFinished
            )
        },
        bottomBar = {
            WizardBottomBar(
                uiState = uiState,
                isBusy = isBusy,
                onEvent = onEvent,
                onFinished = onFinished,
                onNavigateToSyncCenter = onNavigateToSyncCenter
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showStepper) {
                item {
                    BupasStepIndicator(
                        steps = listOf("Cliente", "Dirección", "Artículos", "Confirmar"),
                        currentStepIndex = uiState.step.stepperIndex
                    )
                }
            }

            if (!uiState.networkErrorMessage.isNullOrBlank()) {
                item {
                    WizardNetworkErrorBanner(
                        message = uiState.networkErrorMessage,
                        onRetry = { onEvent(CreateOrderWizardUiEvent.OnRetryInitialLoad) },
                        onDismiss = { onEvent(CreateOrderWizardUiEvent.OnDismissNetworkError) }
                    )
                }
            }

            if (isBusy) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        if (uiState.isSubmittingOrder) {
                            Text(
                                text = "Enviando orden a OIC...",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "La creación de la orden puede tardar varios segundos mientras se confirma con Oracle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                return@LazyColumn
            }

            when (uiState.step) {
                CreateOrderWizardStep.CUSTOMER_SEARCH ->
                    renderCustomerSearchStep(uiState, cedi, onEvent)
                CreateOrderWizardStep.CUSTOMER_DETAIL ->
                    renderCustomerDetailStep(uiState, cedi, onEvent)
                CreateOrderWizardStep.ADDRESS_SELECTION ->
                    renderAddressSelectionStep(uiState, onEvent)
                CreateOrderWizardStep.ARTICLES ->
                    renderArticlesStep(uiState, onEvent)
                CreateOrderWizardStep.PICKUP_VALIDATION ->
                    renderPickupValidationStep(uiState, cedi)
                CreateOrderWizardStep.CONFIRMATION ->
                    renderOrderConfirmationStep(uiState, cedi, onEvent)
                CreateOrderWizardStep.VALIDATION_ERRORS ->
                    renderValidationErrorsStep(uiState, onEvent)
                CreateOrderWizardStep.ORDER_CREATED ->
                    renderOrderCreatedStep(uiState, cedi)
                CreateOrderWizardStep.ORDER_QUEUED_OFFLINE ->
                    renderOrderQueuedOfflineStep(uiState)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WizardTopBar(
    step: CreateOrderWizardStep,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val (title, subtitle) = when (step) {
        CreateOrderWizardStep.CUSTOMER_SEARCH,
        CreateOrderWizardStep.CUSTOMER_DETAIL -> "Nueva orden" to "Paso 1 de 4"
        CreateOrderWizardStep.ADDRESS_SELECTION -> "Nueva orden" to "Paso 2 de 4"
        CreateOrderWizardStep.ARTICLES -> "Nueva orden" to "Paso 3 de 4"
        CreateOrderWizardStep.PICKUP_VALIDATION -> "Validación de recogida" to "Paso 3 de 4"
        CreateOrderWizardStep.CONFIRMATION,
        CreateOrderWizardStep.VALIDATION_ERRORS -> "Nueva orden" to "Paso 4 de 4"
        CreateOrderWizardStep.ORDER_CREATED -> "Orden creada" to null
        CreateOrderWizardStep.ORDER_QUEUED_OFFLINE -> "Orden en cola" to "Pendiente de reenvío"
    }

    val showBack = step != CreateOrderWizardStep.ORDER_CREATED
    val showClose = step in setOf(
        CreateOrderWizardStep.CUSTOMER_SEARCH,
        CreateOrderWizardStep.PICKUP_VALIDATION,
        CreateOrderWizardStep.ORDER_CREATED,
        CreateOrderWizardStep.ORDER_QUEUED_OFFLINE
    )

    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        navigationIcon = {
            if (showBack) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver"
                    )
                }
            }
        },
        actions = {
            if (showClose) {
                IconButton(onClick = onCloseClick) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar"
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun WizardBottomBar(
    uiState: CreateOrderWizardUiState,
    isBusy: Boolean,
    onEvent: (CreateOrderWizardUiEvent) -> Unit,
    onFinished: () -> Unit,
    onNavigateToSyncCenter: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (uiState.step) {
                CreateOrderWizardStep.CUSTOMER_SEARCH -> {
                    BupasPrimaryButton(
                        text = "Continuar",
                        leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = !isBusy && uiState.selectedCustomer != null,
                        onClick = { onEvent(CreateOrderWizardUiEvent.OnOpenCustomerDetail) }
                    )
                }
                CreateOrderWizardStep.CUSTOMER_DETAIL -> {
                    BupasPrimaryButton(
                        text = "Continuar",
                        leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = !isBusy && uiState.selectedClassification != null,
                        onClick = { onEvent(CreateOrderWizardUiEvent.OnOpenAddressSelection) }
                    )
                }
                CreateOrderWizardStep.ADDRESS_SELECTION -> {
                    BupasPrimaryButton(
                        text = "Continuar",
                        leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = !isBusy && uiState.selectedAddress != null,
                        onClick = { onEvent(CreateOrderWizardUiEvent.OnContinueFromAddresses) }
                    )
                }
                CreateOrderWizardStep.ARTICLES -> {
                    val weightFmt = String.format(
                        Locale.forLanguageTag("es-CO"),
                        "%.1f kg",
                        uiState.estimatedWeightKg
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Peso estimado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = weightFmt,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    BupasPrimaryButton(
                        text = "Continuar",
                        leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = !isBusy && uiState.totalUnits > 0,
                        onClick = { onEvent(CreateOrderWizardUiEvent.OnContinueFromArticles) }
                    )
                }
                CreateOrderWizardStep.PICKUP_VALIDATION -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BupasNeutralButton(
                            text = "Corregir",
                            onClick = { onEvent(CreateOrderWizardUiEvent.OnCorrectFromValidation) },
                            modifier = Modifier.weight(0.9f)
                        )
                        BupasPrimaryButton(
                            text = "Continuar",
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                            onClick = { onEvent(CreateOrderWizardUiEvent.OnConfirmValidationSuccess) },
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
                CreateOrderWizardStep.CONFIRMATION -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Idempotency-Key",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = uiState.abbreviatedIdempotencyKey,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    BupasPrimaryButton(
                        text = "Crear orden",
                        leadingIcon = Icons.Default.Check,
                        enabled = !isBusy && uiState.confirmed,
                        isLoading = uiState.isSubmittingOrder,
                        onClick = { onEvent(CreateOrderWizardUiEvent.OnSubmitOrder) }
                    )
                }
                CreateOrderWizardStep.VALIDATION_ERRORS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BupasNeutralButton(
                            text = "Volver",
                            onClick = { onEvent(CreateOrderWizardUiEvent.OnBackStep) },
                            modifier = Modifier.weight(0.85f)
                        )
                        BupasPrimaryButton(
                            text = "Corregir datos",
                            leadingIcon = Icons.Default.Edit,
                            onClick = { onEvent(CreateOrderWizardUiEvent.OnRetryFromValidationErrors) },
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                }
                CreateOrderWizardStep.ORDER_CREATED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BupasNeutralButton(
                            text = "Ver orden",
                            leadingIcon = Icons.AutoMirrored.Filled.ListAlt,
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        )
                        BupasPrimaryButton(
                            text = "Crear otra",
                            leadingIcon = Icons.Default.Add,
                            onClick = { onEvent(CreateOrderWizardUiEvent.OnCreateAnotherOrder) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                CreateOrderWizardStep.ORDER_QUEUED_OFFLINE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BupasNeutralButton(
                            text = "Ver cola",
                            leadingIcon = Icons.Default.Sync,
                            onClick = onNavigateToSyncCenter,
                            modifier = Modifier.weight(1f)
                        )
                        BupasPrimaryButton(
                            text = "Reintentar",
                            leadingIcon = Icons.Default.Sync,
                            isLoading = uiState.isSubmittingOrder,
                            enabled = !isBusy,
                            onClick = { onEvent(CreateOrderWizardUiEvent.OnSubmitOrder) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardNetworkErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRetry) {
                    Text("Reintentar")
                }
                TextButton(onClick = onDismiss) {
                    Text("Ocultar")
                }
            }
        }
    }
}
