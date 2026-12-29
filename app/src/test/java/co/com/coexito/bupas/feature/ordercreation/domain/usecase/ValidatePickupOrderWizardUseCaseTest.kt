package co.com.coexito.bupas.feature.ordercreation.domain.usecase

import co.com.coexito.bupas.feature.ordercreation.domain.model.ClassificationOptionItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerArticleItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.DevolutionTypeItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderValidationIssueCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatePickupOrderWizardUseCaseTest {

    private val useCase = ValidatePickupOrderWizardUseCase()

    private val validClassification = ClassificationOptionItem(
        classificationTypeId = 1L,
        code = "POS",
        name = "POS",
        description = "Posconsumo",
        actaPrefix = "POS",
        defaultForRole = true,
        allowChange = true,
        changeInfoMessage = null
    )

    private val validAddress = CustomerPickupAddressItem(
        addressKey = "ORACLE:1",
        customerErpId = 1L,
        bupasAddressId = null,
        addressSource = "ORACLE",
        nit = "900812345-6",
        businessName = "NOVAFORTUNAS",
        departmentId = 76L,
        departmentName = "Valle",
        cityId = 76001L,
        cityName = "Cali",
        address = "Calle 50 # 45-34",
        billingAccount = "CTA-1",
        primaryEmail = "fact@novafortunas.com.co",
        alternateEmail = "",
        cediId = 10L,
        cediCode = "100",
        cediName = "CEDIS CALI",
        latitude = "3.45",
        longitude = "-76.53",
        locationObservations = "",
        syncStatus = "SYNCED",
        pendingSync = false
    )

    private val validArticles = listOf(
        CustomerArticleItem(101L, "04_00100", "Batería G01", "UN", "G01", 7.3, 14000.0, null)
    )

    @Test
    fun `validacion pasa cuando clasificacion, direccion, correo, tipo devolucion y cantidades son validos`() {
        val result = useCase(
            selectedClassification = validClassification,
            selectedAddress = validAddress,
            primaryEmail = "fact@novafortunas.com.co",
            alternateEmail = "logistica@novafortunas.com.co",
            selectedDevolutionType = DevolutionTypeItem(1L, "RMA", "Baterías plomo-ácido usadas"),
            resolvedOrderTypeOm = OrderTypeOmItem(1L, "CLO", "REC_BAPUS_CLO"),
            articles = validArticles,
            quantities = mapOf(101L to 10)
        )

        assertTrue(result.isValid)
        assertTrue(result.issues.isEmpty())
    }

    @Test
    fun `detecta correo alterno invalido, clasificacion faltante, tipo devolucion y cantidad cero`() {
        val result = useCase(
            selectedClassification = null,
            selectedAddress = validAddress,
            primaryEmail = "",
            alternateEmail = "logistica@",
            selectedDevolutionType = null,
            resolvedOrderTypeOm = OrderTypeOmItem(1L, "CLO", "REC_BAPUS_CLO"),
            articles = validArticles,
            quantities = emptyMap()
        )

        assertFalse(result.isValid)
        assertTrue(result.hasMissingClassification)
        assertTrue(result.hasMissingDevolutionType)
        assertEquals("Formato inválido: falta el dominio.", result.emailErrorMessage)
        assertTrue(result.issues.any { it.code == OrderValidationIssueCode.ZERO_QUANTITY })
    }
}
