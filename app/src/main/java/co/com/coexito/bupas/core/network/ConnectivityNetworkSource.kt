package co.com.coexito.bupas.core.network

import java.io.Closeable

interface ConnectivityNetworkSource {
    fun isCurrentlyOnline(): Boolean

    fun registerCallback(onConnectivityChanged: (Boolean) -> Unit): Closeable
}
