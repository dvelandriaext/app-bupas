package co.com.coexito.bupas.feature.orders.domain.usecase

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidateOrderQueryDateRangeUseCaseTest {

    private val useCase = ValidateOrderQueryDateRangeUseCase()
    private val today = LocalDate.of(2026, 12, 28)

    @Test
    fun `rango igual al dia de consulta es valido`() {
        assertNull(useCase("2026-12-28", "2026-12-28", today))
    }

    @Test
    fun `rango exacto de tres meses hacia atras es valido`() {
        assertNull(useCase("2026-09-28", "2026-12-28", today))
    }

    @Test
    fun `fecha inicial mayor a tres meses desde el dia de consulta es rechazada`() {
        val error = useCase("2026-09-27", "2026-12-28", today)
        assertEquals(ValidateOrderQueryDateRangeUseCase.MAX_LOOKBACK_EXCEEDED_MESSAGE, error)
    }

    @Test
    fun `fecha hasta menor que fecha desde es rechazada`() {
        val error = useCase("2026-12-20", "2026-12-19", today)
        assertEquals(ValidateOrderQueryDateRangeUseCase.INVERTED_RANGE_MESSAGE, error)
    }

    @Test
    fun `fecha hasta mayor a la fecha del dia es rechazada`() {
        val error = useCase("2026-12-28", "2026-12-29", today)
        assertEquals(ValidateOrderQueryDateRangeUseCase.FUTURE_END_DATE_MESSAGE, error)
    }

    @Test
    fun `fecha desde mayor a la fecha del dia es rechazada`() {
        val error = useCase("2026-12-29", "2026-12-29", today)
        assertEquals(ValidateOrderQueryDateRangeUseCase.FUTURE_START_DATE_MESSAGE, error)
    }
}
