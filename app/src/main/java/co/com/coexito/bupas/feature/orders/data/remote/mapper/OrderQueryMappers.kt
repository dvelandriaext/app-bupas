package co.com.coexito.bupas.feature.orders.data.remote.mapper

import co.com.coexito.bupas.feature.orders.data.remote.dto.BackendOrderSummaryDto
import co.com.coexito.bupas.data.remote.dto.BackendPagedResponseDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.OrderStatusCatalogDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.SellerInfoDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.TerritoryResponseDto
import co.com.coexito.bupas.feature.orders.domain.model.OrderQueryPagedResult
import co.com.coexito.bupas.feature.orders.domain.model.OrderQuerySummary
import co.com.coexito.bupas.feature.orders.domain.model.OrderStatusOption
import co.com.coexito.bupas.feature.orders.domain.model.SellerOption
import co.com.coexito.bupas.feature.orders.domain.model.TerritoryOption

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}.*")

fun TerritoryResponseDto.toDomain(): TerritoryOption = TerritoryOption(
    id = territoryId,
    name = territoryName?.trim().orEmpty(),
    number = territoryNumber?.trim().orEmpty()
)

fun OrderStatusCatalogDto.toDomain(): OrderStatusOption = OrderStatusOption(
    id = id,
    code = code?.trim().orEmpty(),
    description = description?.trim().orEmpty()
)

fun SellerInfoDto.toDomain(): SellerOption {
    val fullName = listOfNotNull(
        sellerName?.trim()?.takeIf { it.isNotEmpty() },
        sellerLastName?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(" ")
    return SellerOption(
        id = sellerId,
        code = sellerCode?.trim().orEmpty(),
        fullName = fullName,
        cediId = sellerCediId,
        cediCode = sellerCediCode?.trim().orEmpty(),
        cediName = sellerCediName?.trim().orEmpty()
    )
}

fun BackendOrderSummaryDto.toDomain(): OrderQuerySummary {
    val branchLabel = listOfNotNull(
        branchCode?.trim()?.takeIf { it.isNotEmpty() },
        branchName?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(" - ")
    val sellerLabel = listOfNotNull(
        sellerCode?.trim()?.takeIf { it.isNotEmpty() },
        sellerName?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(" - ")
    val resolvedDate = extractSummaryDate(orderDate)
    val resolvedScheduled = extractSummaryDate(scheduledPickupDate)
    val resolvedStatus = orderStatusDescription?.trim()?.takeIf { it.isNotEmpty() }
        ?: orderStatusCode?.trim()?.takeIf { it.isNotEmpty() }
        ?: processStatus?.trim().orEmpty()
    val resolvedWeight = totalActaWeightKg ?: totalRequestedWeightKg ?: 0.0
    val resolvedValue = totalActaValue ?: totalOrderValue ?: 0.0

    return OrderQuerySummary(
        solicitudId = solicitudId,
        recollectionOm = recollectionOm?.trim().orEmpty(),
        orderDate = resolvedDate,
        scheduledPickupDate = resolvedScheduled,
        orderStatusCode = orderStatusCode?.trim().orEmpty(),
        orderStatusDescription = resolvedStatus,
        fieldCollectionStatus = fieldCollectionStatus?.trim()?.takeIf { it.isNotEmpty() },
        branchLabel = branchLabel,
        sellerLabel = sellerLabel,
        territoryName = territoryName?.trim().orEmpty(),
        customerNit = customerNit?.trim().orEmpty(),
        customerName = customerName?.trim().orEmpty(),
        pickupAddress = pickupAddress?.trim().orEmpty(),
        department = department?.trim().orEmpty(),
        city = city?.trim().orEmpty(),
        devolutionTypeDescription = devolutionTypeDescription?.trim().orEmpty(),
        totalRequestedQuantity = totalRequestedQuantity ?: 0L,
        totalWeightKg = resolvedWeight,
        totalOrderValue = resolvedValue,
        actaNumber = actaNumber?.trim()?.takeIf { it.isNotEmpty() },
        integrationError = integrationError
    )
}

fun BackendPagedResponseDto<BackendOrderSummaryDto>.toDomain(): OrderQueryPagedResult =
    OrderQueryPagedResult(
        items = content.map { it.toDomain() },
        page = page,
        size = size,
        totalElements = totalElements,
        totalPages = totalPages
    )

private fun extractSummaryDate(rawDate: String?): String {
    val trimmed = rawDate?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    return if (ISO_DATE_REGEX.matches(trimmed)) trimmed.take(10) else trimmed
}
