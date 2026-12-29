package co.com.coexito.bupas.domain.shared

interface OfflineCatalogRepository {
    suspend fun getOrderCreationCatalogs(): OfflineOrderCreationCatalogs
    suspend fun searchCustomers(query: String, limit: Int = 100): List<SyncCustomer>
    suspend fun getAddressesByNit(nit: String): List<SyncPickupAddress>
    suspend fun getPricedArticlesByPriceList(priceListId: Long): List<SyncPricedArticle>
    suspend fun getClientPriceListFromCatalog(nitCliente: String): List<PrecioArticuloBupas>
}
