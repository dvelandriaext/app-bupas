package co.com.coexito.bupas.feature.sync.data.remote

import co.com.coexito.bupas.domain.shared.UserSessionProvider
import co.com.coexito.bupas.data.remote.FakeOrderApiService
import co.com.coexito.bupas.feature.sync.data.remote.api.InitialSyncApiService
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncBranchDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncClassificationTypeDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncCustomerDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncCustomerSellerDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncDevolutionTypeDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncManifestDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncOrderTypeDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncPickupAddressDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncPriceListDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncReferenceDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncReferencePriceListDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncResourceLinkDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.ViaDtoPageMetadataDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.ViaDtoPagedResponseDto
import co.com.coexito.bupas.data.remote.mapper.toBackendDetailDto
import co.com.coexito.bupas.domain.shared.BupasUserRole
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/**
 * Implementación fake de [InitialSyncApiService] para desarrollo local (`USE_FAKE_DATA=true`)
 * y pruebas de integración deterministas sin servidor activo.
 */
class FakeInitialSyncApiService(
    private val sessionProvider: UserSessionProvider? = null,
    private val fakeOrderApiService: FakeOrderApiService = FakeOrderApiService(networkDelayMillis = 0L),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
    private val networkDelayMillis: Long = 80L
) : InitialSyncApiService {

    @Volatile
    var isOfflineSimulated: Boolean = false

    override suspend fun getManifest(): SyncManifestDto {
        if (networkDelayMillis > 0L) delay(networkDelayMillis)
        if (isOfflineSimulated) throw IOException("Modo offline simulado en FakeInitialSyncApiService")

        val session = sessionProvider?.sessionFlow?.firstOrNull()
        val effectiveRoles = session?.effectiveRoles ?: setOf(BupasUserRole.CONDUCTOR)

        val includeCommercial = effectiveRoles.any {
            it == BupasUserRole.EJECUTIVO_COMERCIAL ||
                it == BupasUserRole.ADMINISTRADOR ||
                it == BupasUserRole.GERENTE_VENTAS
        }
        val includeDriver = effectiveRoles.contains(BupasUserRole.CONDUCTOR) || !includeCommercial

        val links = buildList {
            if (includeCommercial) {
                add(link("sucursales"))
                add(link("tipos-clasificacion"))
                add(link("tipos-orden"))
                add(link("tipos-devolucion"))
                add(link("clientes"))
                add(link("direcciones"))
                add(link("listas-precio"))
                add(link("referencias"))
                add(link("referencias-listas"))
            }
            if (includeDriver) {
                add(link("ordenes"))
            }
        }
        return SyncManifestDto(
            generatedAt = Instant.now().toString(),
            pageSizeDefault = 200,
            pageSizeMax = 1000,
            resources = links
        )
    }

    override suspend fun getResourcePage(
        resourceName: String,
        page: Int,
        size: Int
    ): ViaDtoPagedResponseDto<JsonObject> {
        if (networkDelayMillis > 0L) delay(networkDelayMillis)
        if (isOfflineSimulated) throw IOException("Modo offline simulado en FakeInitialSyncApiService")
        require(page >= 1) { "page debe ser >= 1" }
        require(size in 1..1000) { "size debe estar entre 1 y 1000" }

        val allItems: List<JsonObject> = when (resourceName) {
            "sucursales" -> sampleBranches().map { json.encodeToJsonElement(it).jsonObject }
            "tipos-clasificacion" -> sampleClassificationTypes().map { json.encodeToJsonElement(it).jsonObject }
            "tipos-orden" -> sampleOrderTypes().map { json.encodeToJsonElement(it).jsonObject }
            "tipos-devolucion" -> sampleDevolutionTypes().map { json.encodeToJsonElement(it).jsonObject }
            "clientes" -> sampleCustomers().map { json.encodeToJsonElement(it).jsonObject }
            "direcciones" -> sampleAddresses().map { json.encodeToJsonElement(it).jsonObject }
            "listas-precio" -> samplePriceLists().map { json.encodeToJsonElement(it).jsonObject }
            "referencias" -> sampleReferences().map { json.encodeToJsonElement(it).jsonObject }
            "referencias-listas" -> sampleReferencePriceLists().map { json.encodeToJsonElement(it).jsonObject }
            "ordenes" -> fakeOrderApiService
                .getAssignedOrders(page = 0, size = 100)
                .content
                .map { dto ->
                    val detail = dto
                    json.encodeToJsonElement(detail).jsonObject
                }
            else -> emptyList()
        }

        val total = allItems.size
        val totalPages = if (total == 0) 0 else ((total + size - 1) / size)
        val zeroBasedPage = page - 1
        val fromIndex = (zeroBasedPage * size).coerceAtMost(total)
        val toIndex = (fromIndex + size).coerceAtMost(total)
        val slice = if (fromIndex < toIndex) allItems.subList(fromIndex, toIndex) else emptyList()

        return ViaDtoPagedResponseDto(
            content = slice,
            page = ViaDtoPageMetadataDto(
                size = size,
                number = zeroBasedPage,
                totalElements = total.toLong(),
                totalPages = totalPages
            )
        )
    }

    private fun link(name: String): SyncResourceLinkDto =
        SyncResourceLinkDto(name = name, href = "/api/v1/sincronizacion/inicial/$name")

    private fun sampleBranches(): List<SyncBranchDto> = listOf(
        SyncBranchDto(
            id = 10L,
            code = "100",
            branchName = "CEDI CALI",
            organizationCode = "B01",
            regionalCode = "1",
            cityCode = "76001",
            subInventory = "BAPUS_CAL",
            branchType = "Cedi Principal",
            status = "A"
        )
    )

    private fun sampleClassificationTypes(): List<SyncClassificationTypeDto> = listOf(
        SyncClassificationTypeDto(
            classificationTypeId = 1L,
            code = "POS",
            name = "POSVENTA",
            description = "Comercio de venta al detal",
            actaPrefix = "POS",
            defaultForRole = true,
            allowChange = true
        ),
        SyncClassificationTypeDto(
            classificationTypeId = 2L,
            code = "INS",
            name = "INSTALADOR",
            description = "Cliente institucional / flotillero",
            actaPrefix = "INS",
            defaultForRole = false,
            allowChange = true
        )
    )

    private fun sampleOrderTypes(): List<SyncOrderTypeDto> = listOf(
        SyncOrderTypeDto(orderTypeOmId = 1L, code = "CLO", description = "REC_BAPUS_CLO"),
        SyncOrderTypeDto(orderTypeOmId = 2L, code = "BOG", description = "REC_BAPUS_BOG")
    )

    private fun sampleDevolutionTypes(): List<SyncDevolutionTypeDto> = listOf(
        SyncDevolutionTypeDto(
            devolutionTypeId = 1L,
            code = "RMA_OTM_CXC",
            description = "Devolución con transporte OTM"
        )
    )

    private fun sampleCustomers(): List<SyncCustomerDto> = listOf(
        SyncCustomerDto(
            clientId = 45678L,
            nit = "900812345-6",
            businessName = "NOVAFORTUNAS S.A.S.",
            partySiteName = "SEDE PRINCIPAL",
            customerLabel = "900812345-6 - NOVAFORTUNAS S.A.S.",
            facturationAccount = "CTA-900812345",
            address = "Calle 50 # 45-34",
            city = "CALI",
            departament = "VALLE DEL CAUCA",
            email = "compras@novafortunas.com.co",
            sellerId = 25L,
            sellerCode = "V01",
            sellerName = "EJECUTIVO BUPAS",
            priceListId = 12L,
            priceListDescription = "LISTA CALI",
            specialPrice = "N",
            initialCediId = 10L,
            assignedSellers = listOf(
                SyncCustomerSellerDto(
                    sellerId = 25L,
                    sellerCode = "V01",
                    sellerName = "EJECUTIVO BUPAS",
                    email = "ejecutivo@coexito.com.co",
                    branchCode = "100",
                    branchName = "CEDI CALI"
                )
            )
        ),
        SyncCustomerDto(
            clientId = 45679L,
            nit = "890456789-2",
            businessName = "FERRETERÍA EL SOL",
            partySiteName = "SEDE NORTE",
            customerLabel = "890456789-2 - FERRETERÍA EL SOL",
            facturationAccount = "CTA-890456789",
            address = "Av. 3N # 24-15",
            city = "CALI",
            departament = "VALLE DEL CAUCA",
            email = "gerencia@ferreteriaelsol.com",
            sellerId = 25L,
            sellerCode = "V01",
            sellerName = "EJECUTIVO BUPAS",
            priceListId = 12L,
            priceListDescription = "LISTA CALI",
            specialPrice = "N",
            initialCediId = 10L
        )
    )

    private fun sampleAddresses(): List<SyncPickupAddressDto> = listOf(
        SyncPickupAddressDto(
            customerErpId = 45678L,
            bupasAddressId = null,
            addressSource = "ORACLE",
            nit = "900812345-6",
            businessName = "NOVAFORTUNAS S.A.S.",
            departmentName = "VALLE DEL CAUCA",
            cityName = "CALI",
            address = "Calle 50 # 45-34",
            primaryEmail = "compras@novafortunas.com.co",
            cediId = 10L,
            cediCode = "100",
            cediName = "CEDI CALI"
        ),
        SyncPickupAddressDto(
            customerErpId = 45678L,
            bupasAddressId = 901L,
            addressSource = "BUPAS",
            nit = "900812345-6",
            businessName = "NOVAFORTUNAS S.A.S.",
            departmentName = "VALLE DEL CAUCA",
            cityName = "CALI",
            address = "Carrera 39C # 46-34",
            primaryEmail = "bodega@novafortunas.com.co",
            cediId = 10L,
            cediCode = "100",
            cediName = "CEDI CALI"
        ),
        SyncPickupAddressDto(
            customerErpId = 45679L,
            bupasAddressId = null,
            addressSource = "ORACLE",
            nit = "890456789-2",
            businessName = "FERRETERÍA EL SOL",
            departmentName = "VALLE DEL CAUCA",
            cityName = "CALI",
            address = "Av. 3N # 24-15",
            primaryEmail = "gerencia@ferreteriaelsol.com",
            cediId = 10L,
            cediCode = "100",
            cediName = "CEDI CALI"
        )
    )

    private fun samplePriceLists(): List<SyncPriceListDto> = listOf(
        SyncPriceListDto(id = 12L, description = "LISTA CALI", specialPrice = "N", status = "A")
    )

    private fun sampleReferences(): List<SyncReferenceDto> = listOf(
        SyncReferenceDto(
            referenceId = 771L,
            referenceCode = "04_00100",
            description = "Batería de Auto Grupo 01",
            unitMeasure = "UND",
            bupasType = "AUTO",
            bupasGroup = "AUTO",
            unitWeight = 7.3
        ),
        SyncReferenceDto(
            referenceId = 772L,
            referenceCode = "04_00107",
            description = "Batería de Auto Grupo 04",
            unitMeasure = "UND",
            bupasType = "AUTO",
            bupasGroup = "AUTO",
            unitWeight = 14.4
        ),
        SyncReferenceDto(
            referenceId = 773L,
            referenceCode = "04_00142",
            description = "Batería de Moto",
            unitMeasure = "UND",
            bupasType = "MOTO",
            bupasGroup = "MOTO_SCRAP",
            unitWeight = 1.42
        )
    )

    private fun sampleReferencePriceLists(): List<SyncReferencePriceListDto> = listOf(
        SyncReferencePriceListDto(
            id = 401L,
            referenceId = 771L,
            referenceCode = "04_00100",
            referenceDescription = "Batería de Auto Grupo 01",
            priceListId = 12L,
            priceListDescription = "LISTA CALI",
            price = 28500.0,
            previousPrice = 27000.0,
            status = "A"
        ),
        SyncReferencePriceListDto(
            id = 402L,
            referenceId = 772L,
            referenceCode = "04_00107",
            referenceDescription = "Batería de Auto Grupo 04",
            priceListId = 12L,
            priceListDescription = "LISTA CALI",
            price = 54000.0,
            previousPrice = 52000.0,
            status = "A"
        ),
        SyncReferencePriceListDto(
            id = 403L,
            referenceId = 773L,
            referenceCode = "04_00142",
            referenceDescription = "Batería de Moto",
            priceListId = 12L,
            priceListDescription = "LISTA CALI",
            price = 7500.0,
            previousPrice = 7200.0,
            status = "A"
        )
    )
}
