package co.com.coexito.bupas.feature.certificate.domain.repository

import co.com.coexito.bupas.domain.shared.EstadoEnvioActa
import co.com.coexito.bupas.domain.shared.EstadoGeneracionActa
import co.com.coexito.bupas.feature.certificate.domain.model.ActaRespel

interface ActaRespelRepository {
    suspend fun getActaBySolicitud(numeroSolicitud: String): Result<ActaRespel> =
        Result.failure(
            NoSuchElementException("No se encontró Acta Respel para la solicitud $numeroSolicitud")
        )

    suspend fun retryActaContingency(numeroSolicitud: String): Result<ActaRespel> =
        getActaBySolicitud(numeroSolicitud)

    suspend fun simulateActaContingencyState(
        numeroSolicitud: String,
        estadoGeneracion: EstadoGeneracionActa,
        estadoEnvio: EstadoEnvioActa,
        detalleError: String?
    ): Result<ActaRespel> = getActaBySolicitud(numeroSolicitud)
}
