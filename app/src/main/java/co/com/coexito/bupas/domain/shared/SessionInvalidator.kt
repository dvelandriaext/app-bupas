package co.com.coexito.bupas.domain.shared

interface SessionInvalidator {
    suspend fun clearSession()
}
