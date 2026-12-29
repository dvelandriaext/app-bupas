package co.com.coexito.bupas.feature.orders.data.remote

import co.com.coexito.bupas.feature.orders.data.remote.api.OrderQueryApiService
import co.com.coexito.bupas.feature.orders.data.remote.dto.BackendOrderSummaryDto
import co.com.coexito.bupas.data.remote.dto.BackendPagedResponseDto
import co.com.coexito.bupas.data.remote.dto.BranchResponseDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.OrderStatusCatalogDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.SellerInfoDto
import co.com.coexito.bupas.data.remote.dto.SessionUserContextDto
import co.com.coexito.bupas.feature.orders.data.remote.dto.TerritoryResponseDto
import co.com.coexito.bupas.data.remote.dto.ValidateSessionResponseDto
import java.time.LocalDate
import kotlinx.coroutines.delay

/**
 * Implementación simulada de [OrderQueryApiService] para pruebas locales y entorno demo
 * (`USE_FAKE_DATA = true`).
 */
class FakeOrderQueryApiService(
    private val networkDelayMillis: Long = 120L,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : OrderQueryApiService {

    private val cedis = listOf(
        BranchResponseDto(id = 13L, code = "500", branchName = "CEDI BQUILLA", status = "A"),
        BranchResponseDto(id = 10L, code = "100", branchName = "CEDI CALI", status = "A"),
        BranchResponseDto(id = 11L, code = "200", branchName = "CEDI BOGOTA", status = "A")
    )

    private val statuses = listOf(
        OrderStatusCatalogDto(id = 1L, code = "BAP-MAN-F2", description = "BAPUS MANUAL F2", status = "A"),
        OrderStatusCatalogDto(id = 2L, code = "ENV-ORCL", description = "ENVIADO A ORACLE", status = "A"),
        OrderStatusCatalogDto(id = 3L, code = "ENV-ORCL-PEND", description = "ENVIANDO A ORACLE", status = "A"),
        OrderStatusCatalogDto(
            id = 4L,
            code = "ERR-DATOS-OM",
            description = "ERROR DE DATOS SERVICIO DE INTEGRACION OM",
            status = "A"
        ),
        OrderStatusCatalogDto(
            id = 5L,
            code = "ERR-SERV-OM",
            description = "ERROR SERVICIO DE INTEGRACION OM",
            status = "A"
        )
    )

    private val territories = listOf(
        TerritoryResponseDto(territoryId = 101L, territoryName = "BARRANQUILLA_ZONA_500-01", territoryNumber = "7"),
        TerritoryResponseDto(territoryId = 102L, territoryName = "ATLANTICO_NORTE_500-02", territoryNumber = "12"),
        TerritoryResponseDto(territoryId = 103L, territoryName = "VALLE_CALI_100-01", territoryNumber = "3")
    )

    private val sellers = listOf(
        SellerInfoDto(
            sellerId = 339L,
            sellerCode = "500C007",
            sellerName = "DIXON ENRIQUE",
            sellerLastName = "MIND",
            sellerBranchCode = "500",
            sellerBranchName = "CEDI BQUILLA",
            sellerCediId = 13L,
            sellerCediCode = "500",
            sellerCediName = "CEDI BQUILLA"
        ),
        SellerInfoDto(
            sellerId = 4412L,
            sellerCode = "100C001",
            sellerName = "CARLOS ANDRES",
            sellerLastName = "PEREZ",
            sellerBranchCode = "100",
            sellerBranchName = "CEDI CALI",
            sellerCediId = 10L,
            sellerCediCode = "100",
            sellerCediName = "CEDI CALI"
        )
    )

    override suspend fun searchOrders(
        page: Int,
        size: Int,
        startDate: String?,
        endDate: String?,
        orderStatusCode: String?,
        branchId: Long?,
        sellerId: Long?,
        territoryId: Long?
    ): BackendPagedResponseDto<BackendOrderSummaryDto> {
        simulateLatency()
        val todayStr = todayProvider().toString()
        val yesterdayStr = todayProvider().minusDays(1).toString()
        val territoryNameFilter = territories.firstOrNull { it.territoryId == territoryId }?.territoryName

        val catalog = listOf(
            BackendOrderSummaryDto(
                solicitudId = 19594L,
                recollectionOm = "713444",
                orderDate = todayStr,
                scheduledPickupDate = todayStr,
                orderStatusCode = "ENV-ORCL",
                orderStatusDescription = "ENVIADO A ORACLE",
                branchId = 13L,
                branchCode = "500",
                branchName = "CEDI BQUILLA",
                customerNit = "890300211-4",
                customerName = "SERVITECA DEL CARIBE S.A.S.",
                pickupAddress = "Cra 45 # 72-10",
                department = "Atlántico",
                city = "Barranquilla",
                sellerId = 339L,
                sellerCode = "500C007",
                sellerName = "DIXON ENRIQUE MIND",
                territoryName = "BARRANQUILLA_ZONA_500-01",
                devolutionTypeDescription = "POS-Posconsumo",
                totalRequestedQuantity = 18L,
                totalRequestedWeightKg = 261.0,
                totalOrderValue = 990000.0
            ),
            BackendOrderSummaryDto(
                solicitudId = 19588L,
                recollectionOm = null,
                orderDate = yesterdayStr,
                scheduledPickupDate = yesterdayStr,
                orderStatusCode = "ERR-SERV-OM",
                orderStatusDescription = "ERROR SERVICIO DE INTEGRACION OM",
                branchId = 13L,
                branchCode = "500",
                branchName = "CEDI BQUILLA",
                customerNit = "900512334-8",
                customerName = "BATERIAS COSTA NORTE LTDA.",
                pickupAddress = "Calle 30 # 18-42",
                department = "Atlántico",
                city = "Soledad",
                sellerId = 339L,
                sellerCode = "500C007",
                sellerName = "DIXON ENRIQUE MIND",
                territoryName = "ATLANTICO_NORTE_500-02",
                devolutionTypeDescription = "INS-Institucional",
                totalRequestedQuantity = 12L,
                totalRequestedWeightKg = 192.0,
                totalOrderValue = 744000.0,
                integrationError = true
            ),
            BackendOrderSummaryDto(
                solicitudId = 19570L,
                recollectionOm = "713210",
                orderDate = todayStr,
                scheduledPickupDate = todayStr,
                orderStatusCode = "ENV-ORCL",
                orderStatusDescription = "ENVIADO A ORACLE",
                fieldCollectionStatus = "RECOLECCION_REALIZADA",
                branchId = 10L,
                branchCode = "100",
                branchName = "CEDI CALI",
                customerNit = "805004712-9",
                customerName = "AUTOCENTRO VALLE S.A.S.",
                pickupAddress = "Av 3N # 45-12",
                department = "Valle del Cauca",
                city = "Cali",
                sellerId = 4412L,
                sellerCode = "100C001",
                sellerName = "CARLOS ANDRES PEREZ",
                territoryName = "VALLE_CALI_100-01",
                devolutionTypeDescription = "POS-Posconsumo",
                totalRequestedQuantity = 10L,
                totalActaQuantity = 10L,
                totalRequestedWeightKg = 145.0,
                totalActaWeightKg = 145.0,
                totalOrderValue = 550000.0,
                totalActaValue = 550000.0,
                actaNumber = "POS-9570"
            )
        )

        val filtered = catalog.filter { row ->
            val datePrefix = row.orderDate?.take(10).orEmpty()
            val afterStart = startDate.isNullOrBlank() || datePrefix >= startDate
            val beforeEnd = endDate.isNullOrBlank() || datePrefix <= endDate
            val statusMatches = orderStatusCode.isNullOrBlank() ||
                row.orderStatusCode.equals(orderStatusCode, ignoreCase = true)
            val branchMatches = branchId == null || row.branchId == branchId
            val sellerMatches = sellerId == null || row.sellerId == sellerId
            val territoryMatches = territoryNameFilter == null ||
                row.territoryName.equals(territoryNameFilter, ignoreCase = true)
            afterStart && beforeEnd && statusMatches && branchMatches && sellerMatches && territoryMatches
        }

        val safePage = page.coerceAtLeast(0)
        val safeSize = size.coerceAtLeast(1)
        val fromIndex = (safePage * safeSize).coerceAtMost(filtered.size)
        val toIndex = (fromIndex + safeSize).coerceAtMost(filtered.size)
        val pageContent = filtered.subList(fromIndex, toIndex)
        val totalPages = if (filtered.isEmpty()) 0 else ((filtered.size + safeSize - 1) / safeSize)

        return BackendPagedResponseDto(
            content = pageContent,
            page = safePage,
            size = safeSize,
            totalElements = filtered.size.toLong(),
            totalPages = totalPages,
            first = safePage == 0,
            last = toIndex >= filtered.size
        )
    }

    override suspend fun getTerritories(): List<TerritoryResponseDto> {
        simulateLatency()
        return territories
    }

    override suspend fun getRecoOrderStatuses(): List<OrderStatusCatalogDto> {
        simulateLatency()
        return statuses
    }

    override suspend fun getCedis(): List<BranchResponseDto> {
        simulateLatency()
        return cedis
    }

    override suspend fun getSellerByEmail(email: String): SellerInfoDto {
        simulateLatency()
        return sellers.first()
    }

    override suspend fun getSellersByBranch(branchCode: String): List<SellerInfoDto> {
        simulateLatency()
        return sellers.filter { it.sellerCediCode.equals(branchCode.trim(), ignoreCase = true) }
    }

    override suspend fun searchSellers(branchCode: String?, filter: String?): List<SellerInfoDto> {
        simulateLatency()
        return sellers.filter { seller ->
            val branchOk = branchCode.isNullOrBlank() ||
                seller.sellerCediCode.equals(branchCode.trim(), ignoreCase = true)
            val filterOk = filter.isNullOrBlank() ||
                seller.sellerCode.orEmpty().contains(filter.trim(), ignoreCase = true) ||
                seller.sellerName.orEmpty().contains(filter.trim(), ignoreCase = true)
            branchOk && filterOk
        }
    }

    override suspend fun validateSession(): ValidateSessionResponseDto {
        simulateLatency()
        return ValidateSessionResponseDto(
            valid = true,
            authProvider = "AZURE_ENTRA_ID_CDA",
            mfaVerified = true,
            user = SessionUserContextDto(
                username = "dixon.mind",
                email = "dixon.mind@coexito.com.co",
                fullName = "DIXON ENRIQUE MIND",
                sellerId = 339L,
                sellerCode = "500C007",
                branchCode = listOf("13"),
                roles = listOf("EJECUTIVO_COMERCIAL_BUPAS")
            )
        )
    }

    private suspend fun simulateLatency() {
        if (networkDelayMillis > 0L) {
            delay(networkDelayMillis)
        }
    }
}
