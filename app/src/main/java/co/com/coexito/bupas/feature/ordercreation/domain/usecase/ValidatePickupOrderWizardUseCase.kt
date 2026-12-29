package co.com.coexito.bupas.feature.ordercreation.domain.usecase

import co.com.coexito.bupas.feature.ordercreation.domain.model.ClassificationOptionItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerArticleItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.DevolutionTypeItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderValidationIssue
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderValidationIssueCode
import co.com.coexito.bupas.feature.ordercreation.domain.model.PickupOrderClientValidationResult
import javax.inject.Inject

/**
 * Validación integral en cliente para el flujo de creación de orden (Láminas 15 y 17 · SPEC-003).
 */
class ValidatePickupOrderWizardUseCase @Inject constructor() {

    operator fun invoke(
        selectedClassification: ClassificationOptionItem?,
        selectedAddress: CustomerPickupAddressItem?,
        primaryEmail: String?,
        alternateEmail: String,
        selectedDevolutionType: DevolutionTypeItem?,
        resolvedOrderTypeOm: OrderTypeOmItem?,
        articles: List<CustomerArticleItem>,
        quantities: Map<Long, Int>
    ): PickupOrderClientValidationResult {
        val issues = mutableListOf<OrderValidationIssue>()
        var emailErrorMessage: String? = null

        if (selectedClassification == null || selectedClassification.classificationTypeId <= 0L) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.CLASSIFICATION_MISSING,
                title = "Clasificación sin definir",
                description = "Selecciona una clasificación válida (POS o INS) para el cliente."
            )
        }

        if (selectedAddress == null || (selectedAddress.customerErpId == null && selectedAddress.bupasAddressId == null)) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.ADDRESS_MISSING,
                title = "Dirección de recogida requerida",
                description = "Selecciona una dirección de recogida válida para el cliente."
            )
        } else if (selectedAddress.syncStatus.equals("ERROR", ignoreCase = true)) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.ADDRESS_SYNC_ERROR,
                title = "Dirección rechazada por Oracle",
                description = "La dirección seleccionada tiene error de sincronización; elige otra."
            )
        }

        val emailValidation = validateEmails(primaryEmail, alternateEmail)
        if (emailValidation != null) {
            emailErrorMessage = emailValidation.second
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.EMAIL_INVALID,
                title = "Correo alterno inválido",
                description = emailValidation.first
            )
        }

        if (selectedDevolutionType == null) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.DEVOLUTION_TYPE_MISSING,
                title = "Tipo de devolución no seleccionado",
                description = "Selecciona un tipo de devolución autorizado."
            )
        }

        if (resolvedOrderTypeOm == null) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.ORDER_TYPE_OM_MISSING,
                title = "Tipo de orden OM no resuelto",
                description = "No se encontró un tipo de orden Oracle OM para el CEDI de la dirección."
            )
        }

        val duplicateRef = articles.groupBy { it.referenceId }.values.firstOrNull { it.size > 1 }?.firstOrNull()
        if (duplicateRef != null) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.DUPLICATE_REFERENCES,
                title = "Referencias duplicadas",
                description = "${duplicateRef.referenceCode} aparece más de una vez. Deja una sola línea por artículo."
            )
        }

        val totalUnits = quantities.values.sum()
        if (totalUnits <= 0) {
            issues += OrderValidationIssue(
                code = OrderValidationIssueCode.ZERO_QUANTITY,
                title = "Cantidad en cero",
                description = "Debes solicitar al menos 1 unidad en un artículo para crear la orden."
            )
        }

        return PickupOrderClientValidationResult(
            isValid = issues.isEmpty(),
            issues = issues,
            emailErrorMessage = emailErrorMessage
        )
    }

    private fun validateEmails(
        primaryEmail: String?,
        alternateEmail: String
    ): Pair<String, String>? {
        val cleanPrimary = primaryEmail?.trim().orEmpty()
        val cleanAlternate = alternateEmail.trim()

        if (cleanPrimary.isEmpty() && cleanAlternate.isEmpty()) {
            val inline = "El ERP del cliente no tiene correo; escribe uno válido (máx. 150)."
            return inline to inline
        }
        if (cleanAlternate.isNotEmpty()) {
            if (cleanAlternate.length > MAX_EMAIL_LENGTH) {
                val inline = "Máximo 150 caracteres."
                return "El correo alterno supera el máximo de 150 caracteres." to inline
            }
            if (!EMAIL_REGEX.matches(cleanAlternate)) {
                val inline = resolveInlineEmailHint(cleanAlternate)
                return "El ERP del cliente requiere un correo válido (máx. 150)." to inline
            }
        }
        return null
    }

    private fun resolveInlineEmailHint(email: String): String {
        val atIdx = email.indexOf('@')
        return when {
            atIdx <= 0 -> "Formato inválido: falta usuario o @."
            atIdx == email.lastIndex || !email.substring(atIdx + 1).contains('.') ->
                "Formato inválido: falta el dominio."
            else -> "Formato de correo electrónico inválido."
        }
    }

    private companion object {
        const val MAX_EMAIL_LENGTH = 150
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
