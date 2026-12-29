package co.com.coexito.bupas.feature.sync.data.remote.api

import co.com.coexito.bupas.feature.sync.data.remote.dto.SyncManifestDto
import co.com.coexito.bupas.feature.sync.data.remote.dto.ViaDtoPagedResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato REST homologado con `MobileInitialSyncController` de `BupasBackend`:
 * descubrimiento de manifiesto por perfil (`/v1/sincronizacion/inicial`) y
 * descarga paginada determinista bajo formato `VIA_DTO` (`/v1/sincronizacion/inicial/{recurso}`).
 *
 * Nota: El backend rechaza el parámetro `sort` con HTTP 400 (`SYNC_SORT_NOT_SUPPORTED`) y espera
 * `page` indexado en base 1 (`page >= 1`).
 */
interface InitialSyncApiService {

    @GET("v1/sincronizacion/inicial")
    suspend fun getManifest(): SyncManifestDto

    @GET("v1/sincronizacion/inicial/{recurso}")
    suspend fun getResourcePage(
        @Path("recurso") resourceName: String,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): ViaDtoPagedResponseDto<JsonObject>
}
