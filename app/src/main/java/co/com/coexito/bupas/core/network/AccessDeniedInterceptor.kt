package co.com.coexito.bupas.core.network

import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

@Singleton
class AccessDeniedInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code != HTTP_FORBIDDEN) return response

        response.body?.close()
        return response.newBuilder()
            .header("Cache-Control", "no-store")
            .body(ACCESS_DENIED_BODY.toResponseBody(JSON_MEDIA_TYPE))
            .build()
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403
        const val ACCESS_DENIED_BODY =
            """{"code":"ACCESS_DENIED","message":"Acceso denegado por falta de permisos."}"""
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
