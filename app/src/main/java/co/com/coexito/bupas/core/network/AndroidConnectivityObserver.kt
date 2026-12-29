package co.com.coexito.bupas.core.network

import co.com.coexito.bupas.core.network.ConnectivityNetworkSource
import co.com.coexito.bupas.core.network.ConnectivityObserver
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

@Singleton
class AndroidConnectivityObserver @Inject constructor(
    private val networkSource: ConnectivityNetworkSource
) : ConnectivityObserver {

    override val isOnline: Flow<Boolean> = callbackFlow {
        trySend(networkSource.isCurrentlyOnline())
        val registration = networkSource.registerCallback { online ->
            trySend(online)
        }
        awaitClose { registration.close() }
    }
        .buffer(Channel.CONFLATED)
        .distinctUntilChanged()

    override fun isCurrentlyOnline(): Boolean = networkSource.isCurrentlyOnline()
}
