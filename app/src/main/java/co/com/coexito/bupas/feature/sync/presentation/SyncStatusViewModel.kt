package co.com.coexito.bupas.feature.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.com.coexito.bupas.feature.sync.domain.model.InitialSyncState
import co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedPickupOrder
import co.com.coexito.bupas.feature.sync.domain.model.SyncTriggerMode
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationOutboxRepository
import co.com.coexito.bupas.feature.sync.domain.usecase.ObserveSyncStateUseCase
import co.com.coexito.bupas.feature.sync.domain.usecase.RunInitialSyncUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SyncStatusViewModel @Inject constructor(
    private val runInitialSyncUseCase: RunInitialSyncUseCase,
    private val observeSyncStateUseCase: ObserveSyncStateUseCase,
    private val orderCreationOutboxRepository: OrderCreationOutboxRepository
) : ViewModel() {

    val syncState: StateFlow<InitialSyncState> = observeSyncStateUseCase()

    val queuedOrders: StateFlow<List<QueuedPickupOrder>> =
        orderCreationOutboxRepository.observeAllQueuedOrders()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    private val _isResendingQueuedOrders = MutableStateFlow(false)
    val isResendingQueuedOrders: StateFlow<Boolean> = _isResendingQueuedOrders.asStateFlow()

    private val _queuedSyncFeedback = MutableStateFlow<String?>(null)
    val queuedSyncFeedback: StateFlow<String?> = _queuedSyncFeedback.asStateFlow()

    private var triggeredForUsername: String? = null

    init {
        viewModelScope.launch {
            observeSyncStateUseCase.refreshFromStorage()
        }
    }

    fun triggerPostLoginSyncIfNeeded(username: String?) {
        val normalized = username?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (triggeredForUsername.equals(normalized, ignoreCase = true)) return
        triggeredForUsername = normalized

        viewModelScope.launch {
            runInitialSyncUseCase(SyncTriggerMode.POST_LOGIN)
        }
    }

    fun refreshAllCatalogs() {
        viewModelScope.launch {
            runInitialSyncUseCase(SyncTriggerMode.MANUAL_REFRESH)
        }
    }

    fun retryResource(resourceName: String) {
        viewModelScope.launch {
            runInitialSyncUseCase.syncResource(resourceName)
        }
    }

    fun resendQueuedOrder(idempotencyKey: String) {
        if (_isResendingQueuedOrders.value) return
        viewModelScope.launch {
            _isResendingQueuedOrders.value = true
            _queuedSyncFeedback.value = null
            orderCreationOutboxRepository.resendQueuedOrder(idempotencyKey)
                .onSuccess { created ->
                    _queuedSyncFeedback.value =
                        "Orden #${created.orderId} (${created.sourceOrder}) enviada con el mismo Idempotency-Key."
                }
                .onFailure { error ->
                    _queuedSyncFeedback.value = error.message
                        ?: "No fue posible reenviar la orden. Se conserva en cola con el mismo Idempotency-Key."
                }
            _isResendingQueuedOrders.value = false
        }
    }

    fun resendAllQueuedOrders() {
        if (_isResendingQueuedOrders.value) return
        viewModelScope.launch {
            _isResendingQueuedOrders.value = true
            _queuedSyncFeedback.value = null
            orderCreationOutboxRepository.resendAllPending()
                .onSuccess { sentCount ->
                    _queuedSyncFeedback.value = if (sentCount > 0) {
                        "$sentCount orden(es) en cola enviadas correctamente."
                    } else {
                        "No hay órdenes pendientes en cola."
                    }
                }
                .onFailure { error ->
                    _queuedSyncFeedback.value = error.message
                        ?: "Algunas órdenes continúan en cola con su Idempotency-Key."
                }
            _isResendingQueuedOrders.value = false
        }
    }

    fun removeQueuedOrder(idempotencyKey: String) {
        viewModelScope.launch {
            orderCreationOutboxRepository.removeQueuedOrder(idempotencyKey)
        }
    }

    fun dismissQueuedSyncFeedback() {
        _queuedSyncFeedback.value = null
    }
}
