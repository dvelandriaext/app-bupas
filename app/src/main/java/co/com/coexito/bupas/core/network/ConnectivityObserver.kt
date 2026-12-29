package co.com.coexito.bupas.core.network

import kotlinx.coroutines.flow.Flow

interface ConnectivityObserver {
    val isOnline: Flow<Boolean>

    fun isCurrentlyOnline(): Boolean
}
