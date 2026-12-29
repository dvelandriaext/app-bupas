package co.com.coexito.bupas.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class BackendErrorPayloadDto(
    val code: String? = null,
    val message: String? = null,
    val description: String? = null,
    val errorDetail: String? = null,
    val validationErrors: Map<String, String>? = null
)
