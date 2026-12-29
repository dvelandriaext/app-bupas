package co.com.coexito.bupas.core.network

import co.com.coexito.bupas.core.network.ConnectivityNetworkSource
import java.io.Closeable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidConnectivityObserverTest {

    @Test
    fun `emite estado inicial y cambios unicos y libera callback al cancelar`() = runTest {
        val source = FakeConnectivityNetworkSource(initialOnline = false)
        val observer = AndroidConnectivityObserver(source)
        val emissions = mutableListOf<Boolean>()
        val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observer.isOnline.collect(emissions::add)
        }

        source.emit(true)
        source.emit(true)
        source.emit(false)
        collection.cancelAndJoin()

        assertEquals(listOf(false, true, false), emissions)
        assertEquals(1, source.unregisterCount)
    }

    private class FakeConnectivityNetworkSource(
        private val initialOnline: Boolean
    ) : ConnectivityNetworkSource {
        private var listener: ((Boolean) -> Unit)? = null
        var unregisterCount = 0
            private set

        override fun isCurrentlyOnline(): Boolean = initialOnline

        override fun registerCallback(onConnectivityChanged: (Boolean) -> Unit): Closeable {
            listener = onConnectivityChanged
            return Closeable {
                listener = null
                unregisterCount++
            }
        }

        fun emit(isOnline: Boolean) {
            listener?.invoke(isOnline)
        }
    }
}
