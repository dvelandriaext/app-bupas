package co.com.coexito.bupas.feature.ordercreation.data.remote

import co.com.coexito.bupas.core.network.HttpTraceMonitor
import co.com.coexito.bupas.feature.ordercreation.data.remote.api.OrderCreationApiService
import co.com.coexito.bupas.data.remote.dto.BranchResponseDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.ClassificationOptionDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderRequestDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CreatePickupOrderResponseDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerDetailDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.CustomerSummaryDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.DevolutionTypeDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.OrderTypeOmDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupAddressDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupOrderArticleItemDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.dto.PickupOrderLinesConfigDto
import co.com.coexito.bupas.data.remote.dto.SessionUserContextDto
import co.com.coexito.bupas.data.remote.dto.ValidateSessionResponseDto
import java.io.IOException
import kotlinx.coroutines.delay

/**
 * Implementación simulada online de [OrderCreationApiService] alineada con `Mayoristas-Coexito-mockups-v2.pdf`
 * (Láminas 10–19) para entornos con `USE_FAKE_DATA = true`.
 */
class FakeOrderCreationApiService(
    private val networkDelayMillis: Long = 180L,
    @Volatile var isOfflineSimulated: Boolean = false,
    private val traceMonitor: HttpTraceMonitor? = null
) : OrderCreationApiService {

    private var nextOrderId = 16694L

    override suspend fun validateSession(): ValidateSessionResponseDto =
        tracedCall("GET", "/v1/autenticacion/sesion") {
            ValidateSessionResponseDto(
                valid = true,
                authProvider = "AZURE_ENTRA_ID_CDA",
                mfaVerified = true,
                user = SessionUserContextDto(
                    username = "diego.montilla",
                    email = "diego.montilla@coexito.com.co",
                    fullName = "Diego E. Montilla",
                    sellerId = 4412L,
                    sellerCode = "500507",
                    branchCode = listOf("10"),
                    roles = listOf("EJECUTIVO_COMERCIAL_BUPAS")
                )
            )
        }

    override suspend fun getCedis(): List<BranchResponseDto> =
        tracedCall("GET", "/v1/sucursales/cedis") {
            listOf(
                BranchResponseDto(
                    id = 10L,
                    code = "100",
                    branchName = "CEDIS CALI",
                    cityCode = "CLO",
                    branchType = "Cedi Principal",
                    status = "A"
                ),
                BranchResponseDto(
                    id = 11L,
                    code = "200",
                    branchName = "CEDIS BOGOTÁ",
                    cityCode = "BOG",
                    branchType = "Cedi Principal",
                    status = "A"
                )
            )
        }

    override suspend fun searchCustomers(filter: String, sellerId: Long?): List<CustomerSummaryDto> =
        tracedCall("GET", "/v1/clientes?filtro=${filter.trim()}") {
            val clean = filter.trim().lowercase()
            val catalog = listOf(
                CustomerSummaryDto(
                    clientId = 1001L,
                    nit = "900812345-6",
                    businessName = "NOVAFORTUNAS S.A.S.",
                    partySiteName = "Sede Principal",
                    customerLabel = "NOVAFORTUNAS S.A.S. · Lista 1",
                    facturationAccount = "CTA-900812345",
                    address = "Calle 50 # 45-34",
                    city = "Cali",
                    departament = "Valle del Cauca",
                    email = "facturacion@novafortunas.com.co"
                ),
                CustomerSummaryDto(
                    clientId = 1002L,
                    nit = "900812345-6",
                    businessName = "NOVAFORTUNAS PLANTA NORTE",
                    partySiteName = "Planta Norte",
                    customerLabel = "NOVAFORTUNAS PLANTA NORTE · Lista 2",
                    facturationAccount = "CTA-900812345-N",
                    address = "Autopista Cali-Yumbo Km 4",
                    city = "Yumbo",
                    departament = "Valle del Cauca",
                    email = "plantanorte@novafortunas.com.co"
                ),
                CustomerSummaryDto(
                    clientId = 1003L,
                    nit = "900812345-6",
                    businessName = "NOVAFORTUNAS SERVICENTRO",
                    partySiteName = "Servicentro",
                    customerLabel = "NOVAFORTUNAS SERVICENTRO · Lista 1",
                    facturationAccount = "CTA-900812345-S",
                    address = "Calle 30 # 22-10",
                    city = "Palmira",
                    departament = "Valle del Cauca",
                    email = "servicentro@novafortunas.com.co"
                )
            )
            if (clean.isBlank()) {
                catalog
            } else {
                catalog.filter {
                    it.businessName.orEmpty().lowercase().contains(clean) ||
                        it.nit.orEmpty().lowercase().contains(clean) ||
                        it.city.orEmpty().lowercase().contains(clean)
                }
            }
        }

    override suspend fun getClassificationOptions(): List<ClassificationOptionDto> =
        tracedCall("GET", "/v1/clientes/tipos-clasificacion") { defaultClassifications() }

    override suspend fun getCustomerDetail(nit: String): CustomerDetailDto =
        tracedCall("GET", "/v1/clientes/$nit") {
            CustomerDetailDto(
                customerErpId = 1001L,
                nit = nit,
                businessName = "NOVAFORTUNAS S.A.S.",
                customerLabel = "NOVAFORTUNAS S.A.S.",
                primaryBillingAccount = "CTA-900812345",
                primaryEmail = "facturacion@novafortunas.com.co",
                defaultClassification = "POS",
                defaultClassificationDescription = "POS (posconsumo)",
                allowClassificationChange = true,
                classificationOptions = defaultClassifications(),
                priceListId = 1L,
                priceListDescription = "Lista 1 · POS",
                sellerId = 4412L,
                sellerCode = "500507",
                sellerName = "Diego E. Montilla",
                initialCediId = 10L,
                initialCediCode = "100",
                initialCediName = "CEDIS CALI"
            )
        }

    override suspend fun getCustomerAddresses(nit: String): List<PickupAddressDto> =
        tracedCall("GET", "/v1/clientes/$nit/direcciones") {
            listOf(
                PickupAddressDto(
                    customerErpId = 5001L,
                    addressSource = "ORACLE",
                    nit = nit,
                    businessName = "NOVAFORTUNAS S.A.S.",
                    departmentId = 76L,
                    departmentName = "Valle del Cauca",
                    cityId = 76001L,
                    cityName = "Cali",
                    address = "Calle 50 # 45-34",
                    billingAccount = "CTA-900812345",
                    primaryEmail = "facturacion@novafortunas.com.co",
                    alternateEmail = "logistica@novafortunas.com.co",
                    cediId = 10L,
                    cediCode = "100",
                    cediName = "CEDIS CALI",
                    latitude = "3.4516",
                    longitude = "-76.5320",
                    locationObservations = "Recibe: Juan Ramírez · 315 862 6874",
                    syncStatus = "SYNCED"
                ),
                PickupAddressDto(
                    bupasAddressId = 9001L,
                    addressSource = "BUPAS",
                    nit = nit,
                    businessName = "NOVAFORTUNAS S.A.S.",
                    departmentId = 76L,
                    departmentName = "Valle del Cauca",
                    cityId = 76001L,
                    cityName = "Cali",
                    address = "Carrera 39C # 46-34",
                    billingAccount = "CTA-900812345",
                    primaryEmail = "facturacion@novafortunas.com.co",
                    alternateEmail = "logistica@novafortunas.com.co",
                    cediId = 10L,
                    cediCode = "100",
                    cediName = "CEDIS CALI",
                    latitude = "3.4281",
                    longitude = "-76.5190",
                    locationObservations = "Recibe: Marina López · 310 556 2211",
                    syncStatus = "PENDING"
                )
            )
        }

    override suspend fun getOrderTypesOm(): List<OrderTypeOmDto> =
        tracedCall("GET", "/v1/ordenes-recoleccion/tipos-orden-om") {
            listOf(
                OrderTypeOmDto(orderTypeOmId = 1L, code = "CLO", description = "REC_BAPUS_CLO"),
                OrderTypeOmDto(orderTypeOmId = 2L, code = "BOG", description = "REC_BAPUS_BOG")
            )
        }

    override suspend fun getDevolutionTypes(): List<DevolutionTypeDto> =
        tracedCall("GET", "/v1/ordenes-recoleccion/tipos-devolucion") {
            sampleDevolutionTypes()
        }

    override suspend fun getOrderLinesConfig(nit: String): PickupOrderLinesConfigDto =
        tracedCall("GET", "/v1/ordenes-recoleccion/clientes/$nit/articulos") {
            PickupOrderLinesConfigDto(
                nit = nit,
                businessName = "NOVAFORTUNAS S.A.S.",
                priceListId = 1L,
                priceListDescription = "Lista 1 · POS",
                devolutionTypes = sampleDevolutionTypes(),
                defaultDevolutionType = sampleDevolutionTypes().first(),
                devolutionTypeReadOnly = true,
                articles = sampleArticles()
            )
        }

    override suspend fun createPickupOrder(
        idempotencyKey: String,
        request: CreatePickupOrderRequestDto
    ): CreatePickupOrderResponseDto =
        tracedCall("POST", "/v1/ordenes-recoleccion", successCode = 201) {
            val id = nextOrderId++
            val totalQty = request.lines.sumOf { it.quantity }
            val articles = sampleArticles().associateBy { it.referenceId }
            val totalWeight = request.lines.sumOf { (articles[it.referenceId]?.unitWeight ?: 10.0) * it.quantity }
            val totalAmount = request.lines.sumOf { (articles[it.referenceId]?.unitPurchaseValue ?: 18000.0) * it.quantity }
            CreatePickupOrderResponseDto(
                orderId = id,
                sourceOrder = "RCO_BAPUS_$id",
                recollectionOm = "713444",
                orderStatusCode = "ENV-ORCL",
                orderStatusDescription = "OM_SOLICITADA",
                processStatus = "OM_SOLICITADA",
                integrationOutcome = "SUCCESS",
                totalQuantity = totalQty,
                totalWeight = totalWeight,
                totalAmount = totalAmount,
                attemptsExecuted = 1,
                message = "La solicitud continúa a planificación (OTM)."
            )
        }

    private suspend fun <T> tracedCall(
        method: String,
        endpoint: String,
        successCode: Int = 200,
        block: () -> T
    ): T {
        val reqId = traceMonitor?.onRequestStarted(method, endpoint, "fake://api$endpoint").orEmpty()
        val start = System.currentTimeMillis()
        return try {
            simulateNetwork()
            val result = block()
            traceMonitor?.onRequestFinished(
                requestId = reqId,
                method = method,
                endpointPath = endpoint,
                fullUrl = "fake://api$endpoint",
                statusCode = successCode,
                isSuccess = true,
                durationMs = System.currentTimeMillis() - start
            )
            result
        } catch (ex: Exception) {
            traceMonitor?.onRequestFinished(
                requestId = reqId,
                method = method,
                endpointPath = endpoint,
                fullUrl = "fake://api$endpoint",
                statusCode = null,
                isSuccess = false,
                durationMs = System.currentTimeMillis() - start,
                errorSummary = ex.message ?: "Error simulado"
            )
            throw ex
        }
    }

    private fun sampleDevolutionTypes(): List<DevolutionTypeDto> = listOf(
        DevolutionTypeDto(
            devolutionTypeId = 1L,
            code = "RMA_OTM_CXC",
            description = "Baterías plomo-ácido usadas"
        )
    )

    private fun sampleArticles(): List<PickupOrderArticleItemDto> = listOf(
        PickupOrderArticleItemDto(referenceId = 101L, referenceCode = "04_00100", description = "Batería de Auto Grupo 01", unitMeasure = "UN", bupasGroup = "Grupo Coexito G01", initialQuantity = 0L, unitWeight = 7.3, unitPurchaseValue = 14560.0),
        PickupOrderArticleItemDto(referenceId = 102L, referenceCode = "04_00107", description = "Batería de Auto Grupo 04", unitMeasure = "UN", bupasGroup = "Grupo Coexito G01", initialQuantity = 0L, unitWeight = 14.4, unitPurchaseValue = 28500.0),
        PickupOrderArticleItemDto(referenceId = 103L, referenceCode = "04_00111", description = "Batería de Auto Grupo 07", unitMeasure = "UN", bupasGroup = "Grupo Coexito G01", initialQuantity = 0L, unitWeight = 17.3, unitPurchaseValue = 34200.0),
        PickupOrderArticleItemDto(referenceId = 104L, referenceCode = "04_00119", description = "Batería de Auto Grupo 02", unitMeasure = "UN", bupasGroup = "Grupo Coexito G01", initialQuantity = 0L, unitWeight = 19.8, unitPurchaseValue = 42100.0),
        PickupOrderArticleItemDto(referenceId = 105L, referenceCode = "04_00125", description = "Batería de Auto Grupo 03", unitMeasure = "UN", bupasGroup = "Grupo Coexito G01", initialQuantity = 0L, unitWeight = 24.7, unitPurchaseValue = 51200.0),
        PickupOrderArticleItemDto(referenceId = 106L, referenceCode = "04_00130", description = "Batería de Auto Grupo 04", unitMeasure = "UN", bupasGroup = "Grupo Coexito G01", initialQuantity = 0L, unitWeight = 36.4, unitPurchaseValue = 72500.0)
    )

    private suspend fun simulateNetwork() {
        if (isOfflineSimulated) {
            throw IOException("Sin conexión simulada")
        }
        if (networkDelayMillis > 0L) {
            delay(networkDelayMillis)
        }
    }

    private fun defaultClassifications(): List<ClassificationOptionDto> = listOf(
        ClassificationOptionDto(
            classificationTypeId = 1L,
            code = "POS",
            name = "POS (posconsumo)",
            description = "Posconsumo habilitado",
            actaPrefix = "POS",
            defaultForRole = true,
            allowChange = true,
            changeInfoMessage = "La orden usará la clasificación POS."
        ),
        ClassificationOptionDto(
            classificationTypeId = 2L,
            code = "INS",
            name = "INS (institucional)",
            description = "Institucional habilitado",
            actaPrefix = "INS",
            defaultForRole = false,
            allowChange = true,
            changeInfoMessage = "La orden usará la clasificación INS."
        )
    )
}
