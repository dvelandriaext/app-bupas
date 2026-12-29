package co.com.coexito.bupas.feature.ordercreation.data.repository

import co.com.coexito.bupas.core.di.IoDispatcher
import co.com.coexito.bupas.data.local.sync.CommercialCatalogDao
import co.com.coexito.bupas.data.local.sync.CustomerSyncDao
import co.com.coexito.bupas.data.local.sync.PricingSyncDao
import co.com.coexito.bupas.data.local.sync.toDomain
import co.com.coexito.bupas.data.local.sync.toPrecioArticuloDomain
import co.com.coexito.bupas.domain.shared.OfflineOrderCreationCatalogs
import co.com.coexito.bupas.domain.shared.PrecioArticuloBupas
import co.com.coexito.bupas.domain.shared.SyncCustomer
import co.com.coexito.bupas.domain.shared.SyncPickupAddress
import co.com.coexito.bupas.domain.shared.SyncPricedArticle
import co.com.coexito.bupas.domain.shared.OfflineCatalogRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class OfflineCatalogRepositoryImpl @Inject constructor(
    private val commercialCatalogDao: CommercialCatalogDao,
    private val customerSyncDao: CustomerSyncDao,
    private val pricingSyncDao: PricingSyncDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : OfflineCatalogRepository {

    override suspend fun getOrderCreationCatalogs(): OfflineOrderCreationCatalogs =
        withContext(ioDispatcher) {
            val branches = commercialCatalogDao.getAllBranches().map { it.toDomain() }
            val classifications = commercialCatalogDao.getAllClassificationTypes().map { it.toDomain() }
            val orderTypes = commercialCatalogDao.getAllOrderTypes().map { it.toDomain() }
            val devolutions = commercialCatalogDao.getAllDevolutionTypes().map { it.toDomain() }
            val customers = customerSyncDao.searchCustomers(query = "", limit = 100)
                .map { it.toDomain() }

            OfflineOrderCreationCatalogs(
                branches = branches,
                classificationTypes = classifications,
                orderTypes = orderTypes,
                devolutionTypes = devolutions,
                customers = customers
            )
        }

    override suspend fun searchCustomers(query: String, limit: Int): List<SyncCustomer> =
        withContext(ioDispatcher) {
            val normalizedQuery = query.trim()
            customerSyncDao.searchCustomers(query = normalizedQuery, limit = limit)
                .map { entity ->
                    val sellers = customerSyncDao.getSellersByNit(entity.nit).map { it.toDomain() }
                    entity.toDomain(sellers)
                }
        }

    override suspend fun getAddressesByNit(nit: String): List<SyncPickupAddress> =
        withContext(ioDispatcher) {
            customerSyncDao.getAddressesByNit(nit).map { it.toDomain() }
        }

    override suspend fun getPricedArticlesByPriceList(priceListId: Long): List<SyncPricedArticle> =
        withContext(ioDispatcher) {
            pricingSyncDao.getPricedReferencesByPriceListId(priceListId).map { it.toDomain() }
        }

    override suspend fun getClientPriceListFromCatalog(nitCliente: String): List<PrecioArticuloBupas> =
        withContext(ioDispatcher) {
            val normalizedNit = nitCliente.trim()
            if (normalizedNit.isEmpty()) return@withContext emptyList()
            val customer = customerSyncDao.findCustomerByNit(normalizedNit)
            val tuples = if (customer?.priceListId != null) {
                pricingSyncDao.getPricedReferencesByPriceListId(customer.priceListId)
            } else {
                pricingSyncDao.getPricedReferencesByCustomerNit(normalizedNit)
            }
            tuples.map { it.toPrecioArticuloDomain() }
        }
}
