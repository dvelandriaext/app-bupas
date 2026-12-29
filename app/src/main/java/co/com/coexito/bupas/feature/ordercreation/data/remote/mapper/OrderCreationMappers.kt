package co.com.coexito.bupas.feature.ordercreation.data.remote.mapper

import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.ClassificationOptionDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderLineRequestDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderRequestDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderResponseDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerDetailDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerSummaryDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.DevolutionTypeDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.OrderTypeOmDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupAddressDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupOrderArticleItemDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupOrderLinesConfigDto
import co.com.coexito.bupas.feature.ordercreation.domain.model.ClassificationOptionItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderLineCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerArticleItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerCommercialDetail
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerSearchItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.DevolutionTypeItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderLinesConfig
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem

fun CustomerSummaryDto.toDomain(): CustomerSearchItem {
    val cleanNit = nit.orEmpty()
    val cleanName = businessName.orEmpty()
    return CustomerSearchItem(
        clientId = clientId ?: "${cleanNit}_$cleanName".hashCode().toLong(),
        nit = cleanNit,
        businessName = cleanName,
        partySiteName = partySiteName.orEmpty(),
        customerLabel = customerLabel.orEmpty(),
        billingAccount = facturationAccount.orEmpty(),
        address = address.orEmpty(),
        city = city.orEmpty(),
        department = departament.orEmpty(),
        email = email.orEmpty()
    )
}

fun ClassificationOptionDto.toDomain(): ClassificationOptionItem = ClassificationOptionItem(
    classificationTypeId = classificationTypeId ?: 0L,
    code = code.orEmpty(),
    name = name.orEmpty(),
    description = description.orEmpty(),
    actaPrefix = actaPrefix.orEmpty(),
    defaultForRole = defaultForRole,
    allowChange = allowChange,
    changeInfoMessage = changeInfoMessage
)

fun CustomerDetailDto.toDomain(): CustomerCommercialDetail = CustomerCommercialDetail(
    customerErpId = customerErpId,
    nit = nit.orEmpty(),
    businessName = businessName.orEmpty(),
    customerLabel = customerLabel.orEmpty(),
    primaryBillingAccount = primaryBillingAccount.orEmpty(),
    primaryEmail = primaryEmail.orEmpty(),
    defaultClassification = defaultClassification.orEmpty(),
    defaultClassificationDescription = defaultClassificationDescription.orEmpty(),
    allowClassificationChange = allowClassificationChange,
    classificationOptions = classificationOptions.orEmpty().map { it.toDomain() },
    priceListId = priceListId,
    priceListDescription = priceListDescription.orEmpty(),
    sellerId = sellerId,
    sellerCode = sellerCode.orEmpty(),
    sellerName = sellerName.orEmpty(),
    initialCediId = initialCediId,
    initialCediCode = initialCediCode.orEmpty(),
    initialCediName = initialCediName.orEmpty()
)

fun PickupAddressDto.toDomain(): CustomerPickupAddressItem {
    val source = addressSource?.ifBlank { "ORACLE" } ?: "ORACLE"
    val cleanAddress = address.orEmpty()
    val resolvedKey = "${source.uppercase()}:${bupasAddressId ?: customerErpId ?: cleanAddress.hashCode()}"
    return CustomerPickupAddressItem(
        addressKey = resolvedKey,
        customerErpId = customerErpId,
        bupasAddressId = bupasAddressId,
        addressSource = source,
        nit = nit.orEmpty(),
        businessName = businessName.orEmpty(),
        departmentId = departmentId,
        departmentName = departmentName.orEmpty(),
        cityId = cityId,
        cityName = cityName.orEmpty(),
        address = cleanAddress,
        billingAccount = billingAccount.orEmpty(),
        primaryEmail = primaryEmail.orEmpty(),
        alternateEmail = alternateEmail.orEmpty(),
        cediId = cediId,
        cediCode = cediCode.orEmpty(),
        cediName = cediName.orEmpty(),
        latitude = latitude.orEmpty(),
        longitude = longitude.orEmpty(),
        locationObservations = locationObservations.orEmpty(),
        syncStatus = syncStatus.orEmpty(),
        pendingSync = pendingSync
    )
}

fun OrderTypeOmDto.toDomain(): OrderTypeOmItem = OrderTypeOmItem(
    orderTypeOmId = orderTypeOmId ?: 0L,
    code = code.orEmpty(),
    description = description.orEmpty()
)

fun DevolutionTypeDto.toDomain(): DevolutionTypeItem = DevolutionTypeItem(
    devolutionTypeId = devolutionTypeId ?: 0L,
    code = code.orEmpty(),
    description = description.orEmpty()
)

fun PickupOrderArticleItemDto.toDomain(): CustomerArticleItem = CustomerArticleItem(
    referenceId = referenceId ?: 0L,
    referenceCode = referenceCode.orEmpty(),
    description = description.orEmpty(),
    unitMeasure = unitMeasure.orEmpty(),
    bupasGroup = bupasGroup.orEmpty(),
    unitWeightKg = unitWeight ?: 0.0,
    unitPurchaseValue = unitPurchaseValue ?: 0.0,
    imageUrl = imageUrl
)

fun PickupOrderLinesConfigDto.toDomain(): OrderLinesConfig = OrderLinesConfig(
    nit = nit.orEmpty(),
    businessName = businessName.orEmpty(),
    priceListId = priceListId,
    priceListDescription = priceListDescription.orEmpty(),
    devolutionTypes = devolutionTypes.orEmpty().map { it.toDomain() },
    defaultDevolutionType = defaultDevolutionType?.toDomain(),
    devolutionTypeReadOnly = devolutionTypeReadOnly,
    articles = articles.orEmpty().map { it.toDomain() }
)

fun CreatePickupOrderCommand.toDto(): CreatePickupOrderRequestDto = CreatePickupOrderRequestDto(
    nit = nit,
    classificationTypeId = classificationTypeId,
    customerErpAddressId = customerErpAddressId,
    bupasAddressId = bupasAddressId,
    branchId = branchId,
    sellerId = sellerId,
    orderTypeOmId = orderTypeOmId,
    billingAccount = billingAccount?.takeIf { it.isNotBlank() },
    alternateEmail = alternateEmail?.takeIf { it.isNotBlank() },
    devolutionTypeId = devolutionTypeId,
    observations = observations?.takeIf { it.isNotBlank() },
    lines = lines.map { line ->
        CreatePickupOrderLineRequestDto(
            referenceId = line.referenceId,
            quantity = line.quantity
        )
    }
)

fun CreatePickupOrderRequestDto.toCommand(): CreatePickupOrderCommand = CreatePickupOrderCommand(
    nit = nit,
    classificationTypeId = classificationTypeId,
    customerErpAddressId = customerErpAddressId,
    bupasAddressId = bupasAddressId,
    branchId = branchId,
    sellerId = sellerId,
    orderTypeOmId = orderTypeOmId,
    billingAccount = billingAccount,
    alternateEmail = alternateEmail,
    devolutionTypeId = devolutionTypeId,
    observations = observations,
    lines = lines.map { line ->
        CreatePickupOrderLineCommand(
            referenceId = line.referenceId,
            quantity = line.quantity
        )
    }
)

fun CreatePickupOrderResponseDto.toDomain(): CreatedPickupOrderResult = CreatedPickupOrderResult(
    orderId = orderId ?: 0L,
    sourceOrder = sourceOrder.orEmpty(),
    recollectionOm = recollectionOm,
    orderStatusCode = orderStatusCode.orEmpty(),
    orderStatusDescription = orderStatusDescription.orEmpty(),
    processStatus = processStatus.orEmpty(),
    integrationOutcome = integrationOutcome.orEmpty(),
    totalQuantity = totalQuantity ?: 0L,
    totalWeightKg = totalWeight ?: 0.0,
    totalAmount = totalAmount ?: 0.0,
    errorCode = errorCode,
    errorDescription = errorDescription,
    message = message.orEmpty()
)
