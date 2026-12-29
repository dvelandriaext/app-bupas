package co.com.coexito.bupas.domain.shared

import kotlinx.coroutines.flow.Flow

interface UserSessionProvider {
    val sessionFlow: Flow<UserSession?>
}
