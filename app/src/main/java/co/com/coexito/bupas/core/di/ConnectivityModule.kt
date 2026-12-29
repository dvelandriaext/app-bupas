package co.com.coexito.bupas.core.di

import co.com.coexito.bupas.core.network.ConnectivityNetworkSource
import co.com.coexito.bupas.core.network.ConnectivityObserver
import co.com.coexito.bupas.core.network.AndroidConnectivityNetworkSource
import co.com.coexito.bupas.core.network.AndroidConnectivityObserver
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.InstallIn
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ConnectivityModule {

    @Binds
    @Singleton
    abstract fun bindConnectivityObserver(
        implementation: AndroidConnectivityObserver
    ): ConnectivityObserver

    @Binds
    @Singleton
    abstract fun bindConnectivityNetworkSource(
        implementation: AndroidConnectivityNetworkSource
    ): ConnectivityNetworkSource
}
