package co.com.coexito.bupas.feature.ordercreation.data.repository

import co.com.coexito.bupas.core.di.IoDispatcher
import co.com.coexito.bupas.data.remote.BackendErrorPayloadDto
import co.com.coexito.bupas.feature.ordercreation.data.remote.api.OrderCreationApiService
import co.com.coexito.bupas.feature.ordercreation.data.remote.mapper.toDomain
import co.com.coexito.bupas.feature.ordercreation.data.remote.mapper.toDto
import co.com.coexito.bupas.data.remote.mapper.toDomain
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatePickupOrderCommand
import co.com.coexito.bupas.feature.ordercreation.domain.model.CreatedPickupOrderResult
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerCommercialDetail
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerPickupAddressItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.CustomerSearchItem
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderLinesConfig
import co.com.coexito.bupas.feature.ordercreation.domain.model.OrderTypeOmItem
import co.com.coexito.bupas.feature.ordercreation.domain.model.TransientOrderSubmissionException
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * Implementación 100% online de [OrderCreationRepository] contra `BupasBackend`.
 */
@Singleton
class OrderCreationRepositoryImpl @Inject constructor(
    private val apiService: OrderCreationApiService,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val json: Json
) : OrderCreationRepository {

    override suspend fun getSessionContext(): Result<OrderCreationSessionContext> =
        executeOnline { apiService.validateSession().toDomain() }

    override suspend fun getCedis(): Result<List<CediBranch>> =
        executeOnline { apiService.getCedis().map { it.toDomain() } }

    override suspend fun searchCustomers(
        filter: String,
        sellerId: Long?
    ): Result<List<CustomerSearchItem>> =
        executeOnline {
            apiService.searchCustomers(filter = filter.trim(), sellerId = sellerId)
                .map { it.toDomain() }
        }

    override suspend fun getCustomerDetail(nit: String): Result<CustomerCommercialDetail> =
        executeOnline { apiService.getCustomerDetail(nit.trim()).toDomain() }

    override suspend fun getCustomerAddresses(nit: String): Result<List<CustomerPickupAddressItem>> =
        executeOnline {
            apiService.getCustomerAddresses(nit.trim()).map { it.toDomain() }
        }

    override suspend fun getOrderTypesOm(): Result<List<OrderTypeOmItem>> =
        executeOnline { apiService.getOrderTypesOm().map { it.toDomain() } }

    override suspend fun getOrderLinesConfig(nit: String): Result<OrderLinesConfig> =
        executeOnline { apiService.getOrderLinesConfig(nit.trim()).toDomain() }

    override suspend fun createPickupOrder(
        command: CreatePickupOrderCommand,
        idempotencyKey: String
    ): Result<CreatedPickupOrderResult> =
        executeOnline {
            apiService.createPickupOrder(
                idempotencyKey = idempotencyKey,
                request = command.toDto()
            ).toDomain()
        }

    private suspend fun <T> executeOnline(block: suspend () -> T): Result<T> =
        withContext(ioDispatcher) {
            try {
                Result.success(block())
            } catch (io: IOException) {
                Result.failure(io)
            } catch (http: HttpException) {
                val message = extractBackendMessage(http)
                val transient = http.code() == HTTP_REQUEST_TIMEOUT ||
                    http.code() == HTTP_TOO_MANY_REQUESTS ||
                    http.code() >= HTTP_SERVER_ERROR_START ||
                    isTransientTimeoutMessage(message)
                if (transient) {
                    Result.failure(TransientOrderSubmissionException(message, http.code(), http))
                } else {
                    Result.failure(IllegalStateException(message, http))
                }
            } catch (other: Exception) {
                Result.failure(other)
            }
        }

    private fun isTransientTimeoutMessage(message: String): Boolean {
        val lower = message.lowercase()
        return lower.contains("timeout") ||
            lower.contains("timed out") ||
            lower.contains("time out") ||
            lower.contains("tiempo de espera") ||
            lower.contains("gateway")
    }

    private companion object {
        const val HTTP_REQUEST_TIMEOUT = 408
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val HTTP_SERVER_ERROR_START = 500
    }

    private fun extractBackendMessage(http: HttpException): String {
        val raw = runCatching { http.response()?.errorBody()?.string() }.getOrNull()
        if (raw.isNullOrBlank()) {
            return "Error HTTP ${http.code()} al comunicarse con BupasBackend."
        }
        val parsed = runCatching { json.decodeFromString<BackendErrorPayloadDto>(raw) }.getOrNull()
        return parsed?.message?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.errorDetail?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Error HTTP ${http.code()} al procesar la solicitud."
    }
}
