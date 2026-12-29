package co.com.coexito.bupas.feature.ordercreation.presentation

import androidx.compose.runtime.Immutable
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.ordercreation.domain.model.ClassificationOptionItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerArticleItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerCommercialDetail
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerSearchItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.DevolutionTypeItem
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderValidationIssue

enum class CreateOrderWizardStep(val stepperIndex: Int) {
    CUSTOMER_SEARCH(0),
    CUSTOMER_DETAIL(0),
    ADDRESS_SELECTION(1),
    ARTICLES(2),
    PICKUP_VALIDATION(2),
    CONFIRMATION(3),
    VALIDATION_ERRORS(3),
    ORDER_CREATED(3),
    ORDER_QUEUED_OFFLINE(3)
}

@Immutable
data class CreateOrderWizardUiState(
    val isLoadingInitial: Boolean = true,
    val isSearchingCustomers: Boolean = false,
    val isLoadingCustomerDetail: Boolean = false,
    val isLoadingArticles: Boolean = false,
    val isSubmittingOrder: Boolean = false,
    val step: CreateOrderWizardStep = CreateOrderWizardStep.CUSTOMER_SEARCH,
    val sessionContext: OrderCreationSessionContext? = null,
    val cedis: List<CediBranch> = emptyList(),
    val activeCedi: CediBranch? = null,
    val orderTypesOm: List<OrderTypeOmItem> = emptyList(),
    val resolvedOrderTypeOm: OrderTypeOmItem? = null,
    val customerQuery: String = "",
    val customers: List<CustomerSearchItem> = emptyList(),
    val selectedCustomer: CustomerSearchItem? = null,
    val customerDetail: CustomerCommercialDetail? = null,
    val classificationOptions: List<ClassificationOptionItem> = emptyList(),
    val selectedClassification: ClassificationOptionItem? = null,
    val alternateEmail: String = "",
    val alternateEmailEditedManually: Boolean = false,
    val addresses: List<CustomerPickupAddressItem> = emptyList(),
    val selectedAddressKey: String? = null,
    val devolutionTypes: List<DevolutionTypeItem> = emptyList(),
    val selectedDevolutionType: DevolutionTypeItem? = null,
    val devolutionTypeReadOnly: Boolean = true,
    val priceListDescription: String = "",
    val articleQuery: String = "",
    val articles: List<CustomerArticleItem> = emptyList(),
    val quantities: Map<Long, Int> = emptyMap(),
    val observations: String = "",
    val confirmed: Boolean = false,
    val idempotencyKey: String = "",
    val queuedRetryCount: Int = 0,
    val queuedReasonMessage: String? = null,
    val validationIssues: List<OrderValidationIssue> = emptyList(),
    val emailValidationError: String? = null,
    val createdOrder: CreatedPickupOrderResult? = null,
    val networkErrorMessage: String? = null
) {
    val selectedAddress: CustomerPickupAddressItem?
        get() = addresses.firstOrNull { it.addressKey == selectedAddressKey }

    val filteredArticles: List<CustomerArticleItem>
        get() {
            val clean = articleQuery.trim()
            if (clean.isEmpty()) return articles
            return articles.filter {
                it.referenceCode.contains(clean, ignoreCase = true) ||
                    it.description.contains(clean, ignoreCase = true) ||
                    it.bupasGroup.contains(clean, ignoreCase = true)
            }
        }

    val selectedArticlesCount: Int
        get() = quantities.count { it.value > 0 }

    val totalUnits: Int
        get() = quantities.values.sum()

    val estimatedWeightKg: Double
        get() = articles.sumOf { art -> (quantities[art.referenceId] ?: 0) * art.unitWeightKg }

    val estimatedValue: Double
        get() = articles.sumOf { art -> (quantities[art.referenceId] ?: 0) * art.unitPurchaseValue }

    val abbreviatedIdempotencyKey: String
        get() = if (idempotencyKey.length >= 10) {
            "${idempotencyKey.take(4)}…${idempotencyKey.takeLast(4)}"
        } else {
            idempotencyKey
        }

    val canChangeClassification: Boolean
        get() {
            if (classificationOptions.size <= 1) return false
            val allowCustomer = customerDetail?.allowClassificationChange ?: true
            val defaultLocked = classificationOptions.any { it.defaultForRole && !it.allowChange }
            return allowCustomer && !defaultLocked
        }
}

sealed interface CreateOrderWizardUiEvent {
    data class OnCustomerQueryChanged(val query: String) : CreateOrderWizardUiEvent
    data class OnCustomerSelected(val customer: CustomerSearchItem) : CreateOrderWizardUiEvent
    data object OnOpenCustomerDetail : CreateOrderWizardUiEvent
    data class OnClassificationSelected(val option: ClassificationOptionItem) : CreateOrderWizardUiEvent
    data class OnAlternateEmailChanged(val email: String) : CreateOrderWizardUiEvent
    data object OnOpenAddressSelection : CreateOrderWizardUiEvent
    data class OnAddressSelected(val addressKey: String) : CreateOrderWizardUiEvent
    data object OnContinueFromAddresses : CreateOrderWizardUiEvent
    data class OnDevolutionTypeSelected(val devolutionType: DevolutionTypeItem) : CreateOrderWizardUiEvent
    data class OnArticleQueryChanged(val query: String) : CreateOrderWizardUiEvent
    data class OnQuantityChanged(val referenceId: Long, val quantity: Int) : CreateOrderWizardUiEvent
    data object OnContinueFromArticles : CreateOrderWizardUiEvent
    data object OnConfirmValidationSuccess : CreateOrderWizardUiEvent
    data object OnCorrectFromValidation : CreateOrderWizardUiEvent
    data class OnObservationsChanged(val observations: String) : CreateOrderWizardUiEvent
    data class OnConfirmationChanged(val confirmed: Boolean) : CreateOrderWizardUiEvent
    data object OnSubmitOrder : CreateOrderWizardUiEvent
    data object OnRetryFromValidationErrors : CreateOrderWizardUiEvent
    data object OnBackStep : CreateOrderWizardUiEvent
    data object OnCreateAnotherOrder : CreateOrderWizardUiEvent
    data object OnRetryInitialLoad : CreateOrderWizardUiEvent
    data object OnDismissNetworkError : CreateOrderWizardUiEvent
}
