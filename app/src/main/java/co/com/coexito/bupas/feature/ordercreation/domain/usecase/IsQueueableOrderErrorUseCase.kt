package co.com.coexito.bupas.feature.ordercreation.domain.usecase

import co.com.coexito.bupas.feature.ordercreation.domain.model.TransientOrderSubmissionException
import java.io.IOException
import javax.inject.Inject

/**
 * Determina si un fallo al enviar la orden es transitorio (timeout, caída de red, 408/429/5xx)
 * y debe conservar la orden en cola de reintento manteniendo el mismo `Idempotency-Key`.
 */
class IsQueueableOrderErrorUseCase @Inject constructor() {

    operator fun invoke(error: Throwable): Boolean {
        if (error is IOException || error is TransientOrderSubmissionException) return true
        val rootCause = error.cause
        if (rootCause is IOException || rootCause is TransientOrderSubmissionException) return true
        val normalizedMessage = listOfNotNull(error.message, rootCause?.message)
            .joinToString(" ")
            .lowercase()
        return TRANSIENT_ERROR_MARKERS.any { normalizedMessage.contains(it) }
    }

    private companion object {
        val TRANSIENT_ERROR_MARKERS = listOf(
            "timeout",
            "timed out",
            "time out",
            "tiempo de espera",
            "gateway",
            "service unavailable",
            "temporarily unavailable",
            "connection reset",
            "broken pipe",
            "failed to connect"
        )
    }
}
