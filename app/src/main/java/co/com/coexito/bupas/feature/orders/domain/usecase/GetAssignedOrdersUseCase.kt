package co.com.coexito.bupas.feature.orders.domain.usecase

import co.com.coexito.bupas.feature.orders.domain.model.AssignedOrdersResult
import co.com.coexito.bupas.feature.orders.domain.model.OrderSearchFilter
import co.com.coexito.bupas.feature.orders.domain.repository.AssignedOrdersRepository
import javax.inject.Inject

class GetAssignedOrdersUseCase @Inject constructor(
    private val orderRepository: AssignedOrdersRepository
) {
    suspend operator fun invoke(
        filter: OrderSearchFilter = OrderSearchFilter()
    ): Result<AssignedOrdersResult> {
        return orderRepository.getAssignedOrders(filter)
    }
}
