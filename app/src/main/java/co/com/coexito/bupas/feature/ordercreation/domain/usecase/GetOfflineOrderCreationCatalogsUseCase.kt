package co.com.coexito.bupas.feature.ordercreation.domain.usecase

import co.com.coexito.bupas.domain.shared.OfflineOrderCreationCatalogs
import co.com.coexito.bupas.domain.shared.SyncCustomer
import co.com.coexito.bupas.domain.shared.SyncPickupAddress
import co.com.coexito.bupas.domain.shared.SyncPricedArticle
import co.com.coexito.bupas.domain.shared.OfflineCatalogRepository
import javax.inject.Inject

class GetOfflineOrderCreationCatalogsUseCase @Inject constructor(
    private val offlineCatalogRepository: OfflineCatalogRepository
) {
    suspend fun loadCatalogs(): OfflineOrderCreationCatalogs =
        offlineCatalogRepository.getOrderCreationCatalogs()

    suspend fun searchCustomers(query: String, limit: Int = 100): List<SyncCustomer> =
        offlineCatalogRepository.searchCustomers(query = query, limit = limit)

    suspend fun getAddressesByNit(nit: String): List<SyncPickupAddress> =
        offlineCatalogRepository.getAddressesByNit(nit)

    suspend fun getPricedArticles(priceListId: Long): List<SyncPricedArticle> =
        offlineCatalogRepository.getPricedArticlesByPriceList(priceListId)
}
