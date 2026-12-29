package co.com.coexito.bupas.feature.orders.domain.usecase

import java.time.LocalDate
import javax.inject.Inject

/**
 * Valida las reglas del rango de fechas para la consulta de órdenes (`GET /v1/ordenes-recoleccion`):
 * 1. La fecha inicial no puede superar 3 meses atrás desde el día de la consulta.
 * 2. La fecha hasta no puede ser menor que la fecha desde.
 * 3. Ni la fecha desde ni la fecha hasta pueden ser mayores a la fecha del día.
 */
class ValidateOrderQueryDateRangeUseCase @Inject constructor() {

    operator fun invoke(
        startDate: String?,
        endDate: String?,
        today: LocalDate = LocalDate.now()
    ): String? {
        if (startDate.isNullOrBlank() || endDate.isNullOrBlank()) {
            return REQUIRED_DATES_MESSAGE
        }

        val start = runCatching { LocalDate.parse(startDate.trim()) }.getOrNull()
            ?: return INVALID_FORMAT_MESSAGE
        val end = runCatching { LocalDate.parse(endDate.trim()) }.getOrNull()
            ?: return INVALID_FORMAT_MESSAGE

        if (start.isAfter(today)) {
            return FUTURE_START_DATE_MESSAGE
        }
        if (end.isAfter(today)) {
            return FUTURE_END_DATE_MESSAGE
        }
        if (end.isBefore(start)) {
            return INVERTED_RANGE_MESSAGE
        }
        val minAllowedDate = today.minusMonths(MAX_LOOKBACK_MONTHS)
        if (start.isBefore(minAllowedDate)) {
            return MAX_LOOKBACK_EXCEEDED_MESSAGE
        }
        return null
    }

    companion object {
        const val MAX_LOOKBACK_MONTHS = 3L
        const val REQUIRED_DATES_MESSAGE = "Debe seleccionar la fecha desde y hasta."
        const val INVALID_FORMAT_MESSAGE = "Formato de fecha inválido."
        const val FUTURE_START_DATE_MESSAGE = "La fecha desde no puede ser mayor a la fecha del día."
        const val FUTURE_END_DATE_MESSAGE = "La fecha hasta no puede ser mayor a la fecha del día."
        const val INVERTED_RANGE_MESSAGE = "La fecha hasta no puede ser menor que la fecha desde."
        const val MAX_LOOKBACK_EXCEEDED_MESSAGE =
            "La fecha inicial no puede ser superior a 3 meses desde el día de la consulta."
    }
}
