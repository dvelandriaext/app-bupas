package co.com.coexito.bupas.data.sync

import co.com.coexito.bupas.data.local.CachedOrderEntity
import co.com.coexito.bupas.data.local.sync.SyncBranchEntity
import co.com.coexito.bupas.data.local.sync.SyncClassificationTypeEntity
import co.com.coexito.bupas.data.local.sync.SyncCustomerEntity
import co.com.coexito.bupas.data.local.sync.SyncCustomerSellerEntity
import co.com.coexito.bupas.data.local.sync.SyncDevolutionTypeEntity
import co.com.coexito.bupas.data.local.sync.SyncOrderTypeEntity
import co.com.coexito.bupas.data.local.sync.SyncPickupAddressEntity
import co.com.coexito.bupas.data.local.sync.SyncPriceListEntity
import co.com.coexito.bupas.data.local.sync.SyncPricedReferenceTuple
import co.com.coexito.bupas.data.local.sync.SyncReferenceEntity
import co.com.coexito.bupas.data.local.sync.SyncReferencePriceListEntity
import co.com.coexito.bupas.data.local.sync.SyncResourceStateEntity
import co.com.coexito.bupas.data.remote.dto.BackendOrderDetailDto
import co.com.coexito.bupas.data.remote.dto.SyncBranchDto
import co.com.coexito.bupas.data.remote.dto.SyncClassificationTypeDto
import co.com.coexito.bupas.data.remote.dto.SyncCustomerDto
import co.com.coexito.bupas.data.remote.dto.SyncDevolutionTypeDto
import co.com.coexito.bupas.data.remote.dto.SyncOrderTypeDto
import co.com.coexito.bupas.data.remote.dto.SyncPickupAddressDto
import co.com.coexito.bupas.data.remote.dto.SyncPriceListDto
import co.com.coexito.bupas.data.remote.dto.SyncReferenceDto
import co.com.coexito.bupas.data.remote.dto.SyncReferencePriceListDto
import co.com.coexito.bupas.data.remote.mapper.toOrderDto
import co.com.coexito.bupas.domain.model.PrecioArticuloBupas
import co.com.coexito.bupas.domain.model.ResourceSyncProgress
import co.com.coexito.bupas.domain.model.SyncBranch
import co.com.coexito.bupas.domain.model.SyncClassificationOption
import co.com.coexito.bupas.domain.model.SyncCustomer
import co.com.coexito.bupas.domain.model.SyncCustomerSeller
import co.com.coexito.bupas.domain.model.SyncDevolutionType
import co.com.coexito.bupas.domain.model.SyncOrderType
import co.com.coexito.bupas.domain.model.SyncPickupAddress
import co.com.coexito.bupas.domain.model.SyncPricedArticle
import co.com.coexito.bupas.domain.model.SyncResourceStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun SyncBranchDto.toEntity(generationId: String): SyncBranchEntity = SyncBranchEntity(
    id = id,
    code = code.orEmpty().trim(),
    branchName = branchName.orEmpty().trim(),
    organizationCode = organizationCode.orEmpty().trim(),
    regionalCode = regionalCode.orEmpty().trim(),
    cityCode = cityCode.orEmpty().trim(),
    subInventory = subInventory.orEmpty().trim(),
    branchType = branchType.orEmpty().trim(),
    status = status.orEmpty().trim(),
    syncGenerationId = generationId
)

fun SyncClassificationTypeDto.toEntity(generationId: String): SyncClassificationTypeEntity =
    SyncClassificationTypeEntity(
        classificationTypeId = classificationTypeId,
        code = code.orEmpty().trim(),
        name = name.orEmpty().trim(),
        description = description.orEmpty().trim(),
        actaPrefix = actaPrefix.orEmpty().trim(),
        defaultForRole = defaultForRole,
        allowChange = allowChange,
        changeInfoMessage = changeInfoMessage?.trim(),
        syncGenerationId = generationId
    )

fun SyncOrderTypeDto.toEntity(generationId: String): SyncOrderTypeEntity = SyncOrderTypeEntity(
    orderTypeOmId = orderTypeOmId,
    code = code.orEmpty().trim(),
    description = description.orEmpty().trim(),
    syncGenerationId = generationId
)

fun SyncDevolutionTypeDto.toEntity(generationId: String): SyncDevolutionTypeEntity =
    SyncDevolutionTypeEntity(
        devolutionTypeId = devolutionTypeId,
        code = code.orEmpty().trim(),
        description = description.orEmpty().trim(),
        syncGenerationId = generationId
    )

fun SyncCustomerDto.toEntity(generationId: String): SyncCustomerEntity = SyncCustomerEntity(
    clientId = clientId,
    nit = nit.orEmpty().trim(),
    businessName = businessName.orEmpty().trim(),
    partySiteName = partySiteName.orEmpty().trim(),
    customerLabel = customerLabel.orEmpty().trim(),
    facturationAccount = facturationAccount.orEmpty().trim(),
    address = address.orEmpty().trim(),
    city = city.orEmpty().trim(),
    departament = departament.orEmpty().trim(),
    email = email.orEmpty().trim(),
    sellerId = sellerId,
    sellerCode = sellerCode.orEmpty().trim(),
    sellerName = sellerName.orEmpty().trim(),
    priceListId = priceListId,
    priceListDescription = priceListDescription.orEmpty().trim(),
    specialPrice = specialPrice.orEmpty().trim(),
    initialCediId = initialCediId,
    syncGenerationId = generationId
)

fun SyncCustomerDto.toSellerEntities(generationId: String): List<SyncCustomerSellerEntity> {
    val normalizedNit = nit.orEmpty().trim().uppercase()
    if (normalizedNit.isEmpty()) return emptyList()
    return assignedSellers.map { seller ->
        SyncCustomerSellerEntity(
            customerNit = normalizedNit,
            sellerId = seller.sellerId,
            sellerCode = seller.sellerCode.orEmpty().trim(),
            sellerName = seller.sellerName.orEmpty().trim(),
            email = seller.email.orEmpty().trim(),
            branchCode = seller.branchCode.orEmpty().trim(),
            branchName = seller.branchName.orEmpty().trim(),
            syncGenerationId = generationId
        )
    }
}

fun SyncPickupAddressDto.toEntity(generationId: String): SyncPickupAddressEntity {
    val source = addressSource.orEmpty().trim().ifEmpty { "ERP" }
    val erpId = customerErpId ?: 0L
    val bupasId = bupasAddressId ?: 0L
    val compositeKey = "$source:$erpId:$bupasId:${nit.orEmpty().trim()}"
    return SyncPickupAddressEntity(
        addressKey = compositeKey,
        customerErpId = customerErpId,
        bupasAddressId = bupasAddressId,
        addressSource = source,
        nit = nit.orEmpty().trim(),
        businessName = businessName.orEmpty().trim(),
        departmentId = departmentId,
        departmentName = departmentName.orEmpty().trim(),
        cityId = cityId,
        cityName = cityName.orEmpty().trim(),
        address = address.orEmpty().trim(),
        billingAccount = billingAccount.orEmpty().trim(),
        primaryEmail = primaryEmail.orEmpty().trim(),
        alternateEmail = alternateEmail?.trim(),
        cediId = cediId,
        cediCode = cediCode.orEmpty().trim(),
        cediName = cediName.orEmpty().trim(),
        customerBranchId = customerBranchId,
        customerBranchCode = customerBranchCode.orEmpty().trim(),
        latitude = latitude?.trim(),
        longitude = longitude?.trim(),
        locationObservations = locationObservations?.trim(),
        syncStatus = syncStatus?.trim(),
        pendingSync = pendingSync,
        syncMessage = syncMessage?.trim(),
        syncGenerationId = generationId
    )
}

fun SyncPriceListDto.toEntity(generationId: String): SyncPriceListEntity = SyncPriceListEntity(
    id = id,
    description = description.orEmpty().trim(),
    specialPrice = specialPrice.orEmpty().trim(),
    status = status.orEmpty().trim(),
    syncGenerationId = generationId
)

fun SyncReferenceDto.toEntity(generationId: String): SyncReferenceEntity = SyncReferenceEntity(
    referenceId = referenceId,
    referenceCode = referenceCode.orEmpty().trim(),
    description = description.orEmpty().trim(),
    unitMeasure = unitMeasure.orEmpty().trim(),
    bupasType = bupasType.orEmpty().trim(),
    bupaModality = bupaModality.orEmpty().trim(),
    bupasGroup = bupasGroup.orEmpty().trim(),
    initialQuantity = initialQuantity,
    unitWeight = unitWeight ?: 0.0,
    unitPurchaseValue = unitPurchaseValue,
    imageUrl = imageUrl?.trim(),
    syncGenerationId = generationId
)

fun SyncReferencePriceListDto.toEntity(generationId: String): SyncReferencePriceListEntity =
    SyncReferencePriceListEntity(
        id = id,
        referenceId = referenceId,
        referenceCode = referenceCode.orEmpty().trim(),
        referenceDescription = referenceDescription.orEmpty().trim(),
        priceListId = priceListId,
        priceListDescription = priceListDescription.orEmpty().trim(),
        price = price ?: 0.0,
        previousPrice = previousPrice,
        status = status.orEmpty().trim(),
        syncGenerationId = generationId
    )

fun BackendOrderDetailDto.toCachedOrderEntity(
    json: Json,
    generationId: String,
    updatedAtEpochMs: Long
): CachedOrderEntity {
    val orderDto = toOrderDto()
    return CachedOrderEntity(
        numeroSolicitud = orderDto.numeroSolicitud.uppercase(),
        orderJson = json.encodeToString(orderDto),
        updatedAtEpochMs = updatedAtEpochMs,
        fechaRecoleccion = orderDto.fechaRecoleccion.trim(),
        estado = orderDto.estado.trim(),
        nitCliente = orderDto.nitCliente.trim(),
        syncGenerationId = generationId
    )
}

fun SyncResourceStateEntity.toDomain(): ResourceSyncProgress = ResourceSyncProgress(
    resourceName = resourceName,
    status = SyncResourceStatus.entries.firstOrNull { it.name == status } ?: SyncResourceStatus.IDLE,
    syncedItems = syncedItems,
    totalItems = totalElements,
    currentPage = lastCompletedPage,
    totalPages = totalPages,
    lastSyncedAtEpochMs = lastSyncedAtEpochMs,
    errorMessage = errorMessage
)

fun SyncBranchEntity.toDomain(): SyncBranch = SyncBranch(
    id = id,
    code = code,
    branchName = branchName,
    branchType = branchType
)

fun SyncClassificationTypeEntity.toDomain(): SyncClassificationOption = SyncClassificationOption(
    classificationTypeId = classificationTypeId,
    code = code,
    name = name,
    actaPrefix = actaPrefix,
    defaultForRole = defaultForRole,
    allowChange = allowChange
)

fun SyncOrderTypeEntity.toDomain(): SyncOrderType = SyncOrderType(
    orderTypeOmId = orderTypeOmId,
    code = code,
    description = description
)

fun SyncDevolutionTypeEntity.toDomain(): SyncDevolutionType = SyncDevolutionType(
    devolutionTypeId = devolutionTypeId,
    code = code,
    description = description
)

fun SyncCustomerEntity.toDomain(
    sellers: List<SyncCustomerSeller> = emptyList()
): SyncCustomer = SyncCustomer(
    clientId = clientId,
    nit = nit,
    businessName = businessName,
    partySiteName = partySiteName,
    customerLabel = customerLabel,
    address = address,
    city = city,
    departament = departament,
    email = email,
    priceListId = priceListId,
    priceListDescription = priceListDescription,
    specialPrice = specialPrice,
    initialCediId = initialCediId,
    assignedSellers = sellers
)

fun SyncCustomerSellerEntity.toDomain(): SyncCustomerSeller = SyncCustomerSeller(
    sellerId = sellerId,
    sellerCode = sellerCode,
    sellerName = sellerName,
    email = email,
    branchCode = branchCode,
    branchName = branchName
)

fun SyncPickupAddressEntity.toDomain(): SyncPickupAddress = SyncPickupAddress(
    addressKey = addressKey,
    customerErpId = customerErpId,
    bupasAddressId = bupasAddressId,
    addressSource = addressSource,
    nit = nit,
    businessName = businessName,
    departmentName = departmentName,
    cityName = cityName,
    address = address,
    primaryEmail = primaryEmail,
    cediCode = cediCode,
    cediName = cediName
)

fun SyncPricedReferenceTuple.toDomain(): SyncPricedArticle = SyncPricedArticle(
    referenceId = referenceId,
    referenceCode = referenceCode,
    description = description,
    unitMeasure = unitMeasure,
    bupasGroup = bupasGroup,
    unitWeightKg = unitWeight,
    unitPurchaseValue = unitPurchaseValue,
    imageUrl = imageUrl
)

fun SyncPricedReferenceTuple.toPrecioArticuloDomain(): PrecioArticuloBupas = PrecioArticuloBupas(
    codigoArticulo = referenceCode,
    descripcion = description,
    pesoUnitarioKg = unitWeight,
    valorCompraUnitario = unitPurchaseValue
)
