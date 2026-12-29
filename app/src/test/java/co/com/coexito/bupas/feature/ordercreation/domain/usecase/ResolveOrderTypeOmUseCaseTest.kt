package co.com.coexito.bupas.feature.ordercreation.domain.usecase

import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResolveOrderTypeOmUseCaseTest {

    private val useCase = ResolveOrderTypeOmUseCase()

    private val cedis = listOf(
        CediBranch(id = 10L, code = "100", branchName = "CEDIS CALI", cityCode = "CLO", branchType = "Cedi Principal"),
        CediBranch(id = 11L, code = "200", branchName = "CEDIS BOGOTÁ", cityCode = "BOG", branchType = "Cedi Principal")
    )

    private val orderTypes = listOf(
        OrderTypeOmItem(orderTypeOmId = 1L, code = "CLO", description = "REC_BAPUS_CLO"),
        OrderTypeOmItem(orderTypeOmId = 2L, code = "BOG", description = "REC_BAPUS_BOG")
    )

    @Test
    fun `resuelve orderTypeOmId segun el CEDI de la direccion seleccionada`() {
        val address = CustomerPickupAddressItem(
            addressKey = "ORACLE:5002",
            customerErpId = 5002L,
            bupasAddressId = null,
            addressSource = "ORACLE",
            nit = "900812345-6",
            businessName = "NOVAFORTUNAS S.A.S.",
            departmentId = 11L,
            departmentName = "Bogotá D.C.",
            cityId = 11001L,
            cityName = "Bogotá",
            address = "Calle 80 # 12-34",
            billingAccount = "CTA-1",
            primaryEmail = "fact@novafortunas.com.co",
            alternateEmail = "",
            cediId = 11L,
            cediCode = "200",
            cediName = "CEDIS BOGOTÁ",
            latitude = "4.6",
            longitude = "-74.0",
            locationObservations = "",
            syncStatus = "SYNCED",
            pendingSync = false
        )

        val resolved = useCase(
            address = address,
            customerDetail = null,
            cedis = cedis,
            fallbackBranch = cedis.first(),
            orderTypesOm = orderTypes
        )

        assertEquals(11L, resolved.resolvedBranch?.id)
        assertEquals(2L, resolved.orderTypeOm?.orderTypeOmId)
        assertEquals("BOG", resolved.orderTypeOm?.code)
    }

    @Test
    fun `retorna orderTypeOm null cuando no existe coincidencia en catalogo`() {
        val result = useCase(
            address = null,
            customerDetail = null,
            cedis = emptyList(),
            fallbackBranch = CediBranch(99L, "999", "OTRO", "MDE", "Cedi"),
            orderTypesOm = orderTypes
        )

        assertNull(result.orderTypeOm)
    }
}
