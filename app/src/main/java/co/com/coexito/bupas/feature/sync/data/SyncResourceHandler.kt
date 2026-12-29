package co.com.coexito.bupas.feature.sync.data

import kotlinx.serialization.json.JsonObject

/**
 * Contrato Strategy (SRP + OCP) para procesar y almacenar en Room un recurso
 * descubierto en el manifiesto `/v1/sincronizacion/inicial`.
 */
interface SyncResourceHandler {
    val resourceName: String

    suspend fun persistPage(
        items: List<JsonObject>,
        syncGenerationId: String,
        pageIndexOneBased: Int
    ): Int

    suspend fun finalizeSnapshot(syncGenerationId: String)

    suspend fun clearAll()
}
