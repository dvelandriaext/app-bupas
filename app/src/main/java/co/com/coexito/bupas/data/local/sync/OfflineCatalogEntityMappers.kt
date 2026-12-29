package co.com.coexito.bupas.data.local.sync

import co.com.coexito.bupas.domain.shared.PrecioArticuloBupas
import co.com.coexito.bupas.domain.shared.SyncBranch
import co.com.coexito.bupas.domain.shared.SyncClassificationOption
import co.com.coexito.bupas.domain.shared.SyncCustomer
import co.com.coexito.bupas.domain.shared.SyncCustomerSeller
import co.com.coexito.bupas.domain.shared.SyncDevolutionType
import co.com.coexito.bupas.domain.shared.SyncOrderType
import co.com.coexito.bupas.domain.shared.SyncPickupAddress
import co.com.coexito.bupas.domain.shared.SyncPricedArticle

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
