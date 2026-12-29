package co.com.coexito.bupas.core.security

import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionTokenProvider @Inject constructor() {

    private val accessToken = AtomicReference<String?>(null)

    fun currentAccessToken(): String? = accessToken.get()

    fun updateAccessToken(value: String?) {
        accessToken.set(value?.takeIf(String::isNotBlank))
    }

    fun invalidate(): Boolean = accessToken.getAndSet(null) != null
}
