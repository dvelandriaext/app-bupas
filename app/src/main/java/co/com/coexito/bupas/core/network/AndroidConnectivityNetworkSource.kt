package co.com.coexito.bupas.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import co.com.coexito.bupas.core.network.ConnectivityNetworkSource
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.Closeable
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidConnectivityNetworkSource @Inject constructor(
    @ApplicationContext context: Context
) : ConnectivityNetworkSource {

    private val connectivityManager = requireNotNull(
        context.getSystemService(ConnectivityManager::class.java)
    ) {
        "ConnectivityManager is unavailable"
    }

    override fun isCurrentlyOnline(): Boolean =
        connectivityManager.activeNetwork
            ?.let(connectivityManager::getNetworkCapabilities)
            ?.hasValidatedInternet() == true

    override fun registerCallback(onConnectivityChanged: (Boolean) -> Unit): Closeable {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                onConnectivityChanged(networkCapabilities.hasValidatedInternet())
            }

            override fun onLost(network: Network) {
                onConnectivityChanged(false)
            }
        }

        connectivityManager.registerDefaultNetworkCallback(callback)
        return Closeable { connectivityManager.unregisterNetworkCallback(callback) }
    }

    private fun NetworkCapabilities.hasValidatedInternet(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
