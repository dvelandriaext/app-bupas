package co.com.coexito.bupas.feature.orders.domain.usecase

import co.com.coexito.bupas.domain.shared.OrdenRecoleccion
import co.com.coexito.bupas.feature.orders.domain.repository.AssignedOrdersRepository
import javax.inject.Inject

class GetOrderBySolicitudUseCase @Inject constructor(
    private val orderRepository: AssignedOrdersRepository
) {
    suspend operator fun invoke(numeroSolicitud: String): Result<OrdenRecoleccion> {
        return orderRepository.getOrderBySolicitud(numeroSolicitud)
    }
}
