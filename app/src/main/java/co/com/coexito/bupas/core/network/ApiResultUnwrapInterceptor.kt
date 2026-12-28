package co.com.coexito.bupas.core.network

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * Interceptor HTTP homologado con `apiResultInterceptor` de `BupasFrontend`.
 * Desempaqueta automáticamente el envelope estándar `Result<T>` de `BupasBackend`
 * (`{ success, status, message, data, timestamp }`) retornando el objeto `data`,
 * o propagando un código HTTP de error cuando `success == false`.
 */
@Singleton
class ApiResultUnwrapInterceptor @Inject constructor(
    private val json: Json
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val rawBody = response.body ?: return response
        val contentType = rawBody.contentType()
        if (contentType != null && !contentType.subtype.contains("json", ignoreCase = true)) {
            return response
        }

        val bodyText = rawBody.string()
        if (bodyText.isBlank()) {
            return response.newBuilder()
                .body(bodyText.toResponseBody(contentType ?: JSON_MEDIA_TYPE))
                .build()
        }

        val parsedObject = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull()
        if (parsedObject == null || !isBackendResultEnvelope(parsedObject)) {
            return response.newBuilder()
                .body(bodyText.toResponseBody(contentType ?: JSON_MEDIA_TYPE))
                .build()
        }

        val success = parsedObject["success"]?.jsonPrimitive?.booleanOrNull == true
        val envelopeStatus = parsedObject["status"]?.jsonPrimitive?.intOrNull ?: response.code
        val resolvedMediaType = contentType ?: JSON_MEDIA_TYPE

        if (!success) {
            val errorCode = if (envelopeStatus >= HTTP_BAD_REQUEST) envelopeStatus else HTTP_BAD_REQUEST
            return response.newBuilder()
                .code(errorCode)
                .body(bodyText.toResponseBody(resolvedMediaType))
                .build()
        }

        val dataElement = parsedObject["data"]
        val unwrappedBody = if (dataElement == null || dataElement.toString() == "null") {
            "{}"
        } else {
            dataElement.toString()
        }

        return response.newBuilder()
            .body(unwrappedBody.toResponseBody(resolvedMediaType))
            .build()
    }

    private fun isBackendResultEnvelope(candidate: JsonObject): Boolean {
        val hasSuccess = candidate["success"]?.jsonPrimitive?.booleanOrNull != null
        val hasStatus = candidate["status"]?.jsonPrimitive?.intOrNull != null
        val hasMessage = candidate["message"]?.jsonPrimitive?.isString == true
        val hasTimestamp = candidate["timestamp"]?.jsonPrimitive?.isString == true
        return hasSuccess && hasStatus && hasMessage && hasTimestamp
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val HTTP_BAD_REQUEST = 400
    }
}
