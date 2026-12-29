package co.com.coexito.bupas.feature.certificate.domain.usecase

import co.com.coexito.bupas.feature.certificate.domain.model.ActaRespel
import co.com.coexito.bupas.feature.certificate.domain.repository.ActaRespelRepository
import javax.inject.Inject

/**
 * Caso de uso para consultar la trazabilidad y el documento oficial del Acta Respel
 * asociada a una orden de recolección (HU-007 CA 3).
 */
class GetActaRespelUseCase @Inject constructor(
    private val orderRepository: ActaRespelRepository
) {
    suspend operator fun invoke(numeroSolicitud: String): Result<ActaRespel> {
        return orderRepository.getActaBySolicitud(numeroSolicitud)
    }
}
