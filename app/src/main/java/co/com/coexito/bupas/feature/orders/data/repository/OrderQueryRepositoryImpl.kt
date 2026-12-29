package co.com.coexito.bupas.feature.orders.data.repository

import co.com.coexito.bupas.core.di.IoDispatcher
import co.com.coexito.bupas.data.remote.BackendErrorPayloadDto
import co.com.coexito.bupas.feature.orders.data.remote.api.OrderQueryApiService
import co.com.coexito.bupas.feature.orders.data.remote.mapper.toDomain
import co.com.coexito.bupas.data.remote.mapper.toDomain
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.orders.domain.model.OrderQueryCriteria
import co.com.coexito.bupas.feature.orders.domain.model.OrderQueryPagedResult
import co.com.coexito.bupas.feature.orders.domain.model.OrderStatusOption
import co.com.coexito.bupas.feature.orders.domain.model.SellerOption
import co.com.coexito.bupas.feature.orders.domain.model.TerritoryOption
import co.com.coexito.bupas.feature.orders.domain.repository.OrderQueryRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * Implementación online de [OrderQueryRepository] contra los endpoints REST de `BupasBackend`:
 * `GET /v1/ordenes-recoleccion`, `/v1/territorios`, `/v1/procesos-orden/RECO/estados`,
 * `/v1/sucursales/cedis` y `/v1/vendedores`.
 */
@Singleton
class OrderQueryRepositoryImpl @Inject constructor(
    private val apiService: OrderQueryApiService,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val json: Json
) : OrderQueryRepository {

    override suspend fun searchOrders(
        criteria: OrderQueryCriteria
    ): Result<OrderQueryPagedResult> = executeOnline {
        apiService.searchOrders(
            page = criteria.page.coerceAtLeast(0),
            size = criteria.size.coerceAtLeast(1),
            startDate = criteria.startDate.trim().takeIf { it.isNotEmpty() },
            endDate = criteria.endDate.trim().takeIf { it.isNotEmpty() },
            orderStatusCode = criteria.orderStatusCode?.trim()?.takeIf { it.isNotEmpty() },
            branchId = criteria.branchId,
            sellerId = criteria.sellerId,
            territoryId = criteria.territoryId
        ).toDomain()
    }

    override suspend fun getCedis(): Result<List<CediBranch>> = executeOnline {
        apiService.getCedis()
            .map { it.toDomain() }
            .sortedBy { it.code }
    }

    override suspend fun getRecoOrderStatuses(): Result<List<OrderStatusOption>> = executeOnline {
        apiService.getRecoOrderStatuses()
            .filter { it.status.isNullOrBlank() || it.status.equals("A", ignoreCase = true) }
            .map { it.toDomain() }
            .filter { it.code.isNotBlank() && it.description.isNotBlank() }
    }

    override suspend fun getTerritories(): Result<List<TerritoryOption>> = executeOnline {
        apiService.getTerritories()
            .map { it.toDomain() }
            .filter { it.name.isNotBlank() }
    }

    override suspend fun getSellerByEmail(email: String): Result<SellerOption> = executeOnline {
        apiService.getSellerByEmail(email.trim()).toDomain()
    }

    override suspend fun getSellersByBranch(branchCode: String): Result<List<SellerOption>> = executeOnline {
        apiService.getSellersByBranch(branchCode.trim()).map { it.toDomain() }
    }

    override suspend fun searchSellers(
        branchCode: String?,
        filter: String?
    ): Result<List<SellerOption>> = executeOnline {
        apiService.searchSellers(
            branchCode = branchCode?.trim()?.takeIf { it.isNotEmpty() },
            filter = filter?.trim()?.takeIf { it.isNotEmpty() }
        ).map { it.toDomain() }
    }

    override suspend fun getSessionContext(): Result<OrderCreationSessionContext> = executeOnline {
        apiService.validateSession().toDomain()
    }

    private suspend fun <T> executeOnline(block: suspend () -> T): Result<T> =
        withContext(ioDispatcher) {
            try {
                Result.success(block())
            } catch (io: IOException) {
                Result.failure(
                    IllegalStateException(
                        "No se logró establecer conexión con el servidor. Verifique su red.",
                        io
                    )
                )
            } catch (http: HttpException) {
                Result.failure(
                    IllegalStateException(extractBackendMessage(http), http)
                )
            } catch (other: Exception) {
                Result.failure(other)
            }
        }

    private fun extractBackendMessage(http: HttpException): String {
        val raw = runCatching { http.response()?.errorBody()?.string() }.getOrNull()
        if (raw.isNullOrBlank()) {
            return "Error HTTP ${http.code()} al consultar órdenes."
        }
        val parsed = runCatching { json.decodeFromString<BackendErrorPayloadDto>(raw) }.getOrNull()
        return parsed?.message?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.errorDetail?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Error HTTP ${http.code()} al consultar órdenes."
    }
}
