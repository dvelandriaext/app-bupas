package co.com.coexito.bupas.feature.ordercreation.domain.usecase

import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerCommercialDetail
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem
import javax.inject.Inject

data class ResolvedOrderTypeOm(
    val resolvedBranch: CediBranch?,
    val orderTypeOm: OrderTypeOmItem?
)

/**
 * Resuelve automáticamente el CEDI y el `orderTypeOmId` al seleccionar la dirección de recogida,
 * cruzando `cediId` / `cediCode` con el catálogo de CEDIs (`cityCode`) y `tipos-orden-om`.
 */
class ResolveOrderTypeOmUseCase @Inject constructor() {

    operator fun invoke(
        address: CustomerPickupAddressItem?,
        customerDetail: CustomerCommercialDetail?,
        cedis: List<CediBranch>,
        fallbackBranch: CediBranch?,
        orderTypesOm: List<OrderTypeOmItem>
    ): ResolvedOrderTypeOm {
        val branch = resolveBranch(address, customerDetail, cedis, fallbackBranch)
        val matchedOrderType = matchOrderTypeOm(branch, address, orderTypesOm)
        return ResolvedOrderTypeOm(
            resolvedBranch = branch,
            orderTypeOm = matchedOrderType
        )
    }

    private fun resolveBranch(
        address: CustomerPickupAddressItem?,
        customerDetail: CustomerCommercialDetail?,
        cedis: List<CediBranch>,
        fallbackBranch: CediBranch?
    ): CediBranch? {
        findBranchInCatalog(cedis, address?.cediId, address?.cediCode)?.let { return it }
        findBranchInCatalog(cedis, customerDetail?.initialCediId, customerDetail?.initialCediCode)?.let { return it }
        return fallbackBranch
    }

    private fun findBranchInCatalog(
        cedis: List<CediBranch>,
        cediId: Long?,
        cediCode: String?
    ): CediBranch? {
        if (cediId != null && cediId > 0L) {
            cedis.firstOrNull { it.id == cediId }?.let { return it }
        }
        val cleanCode = cediCode?.trim().orEmpty()
        if (cleanCode.isNotEmpty()) {
            cedis.firstOrNull { it.code.equals(cleanCode, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun matchOrderTypeOm(
        branch: CediBranch?,
        address: CustomerPickupAddressItem?,
        orderTypesOm: List<OrderTypeOmItem>
    ): OrderTypeOmItem? {
        if (orderTypesOm.isEmpty()) return null
        val candidates = listOfNotNull(
            branch?.cityCode?.trim()?.takeIf { it.isNotEmpty() },
            branch?.code?.trim()?.takeIf { it.isNotEmpty() },
            address?.cediCode?.trim()?.takeIf { it.isNotEmpty() }
        )
        for (candidate in candidates) {
            orderTypesOm.firstOrNull { it.code.equals(candidate, ignoreCase = true) }
                ?.let { return it }
        }
        return null
    }
}
