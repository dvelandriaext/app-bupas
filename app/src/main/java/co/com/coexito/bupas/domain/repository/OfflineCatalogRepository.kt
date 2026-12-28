package co.com.coexito.bupas.domain.repository

import co.com.coexito.bupas.domain.model.OfflineOrderCreationCatalogs
import co.com.coexito.bupas.domain.model.PrecioArticuloBupas
import co.com.coexito.bupas.domain.model.SyncCustomer
import co.com.coexito.bupas.domain.model.SyncPickupAddress
import co.com.coexito.bupas.domain.model.SyncPricedArticle

interface OfflineCatalogRepository {
    suspend fun getOrderCreationCatalogs(): OfflineOrderCreationCatalogs
    suspend fun searchCustomers(query: String, limit: Int = 100): List<SyncCustomer>
    suspend fun getAddressesByNit(nit: String): List<SyncPickupAddress>
    suspend fun getPricedArticlesByPriceList(priceListId: Long): List<SyncPricedArticle>
    suspend fun getClientPriceListFromCatalog(nitCliente: String): List<PrecioArticuloBupas>
}
