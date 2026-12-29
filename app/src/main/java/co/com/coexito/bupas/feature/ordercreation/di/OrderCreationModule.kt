package co.com.coexito.bupas.feature.ordercreation.di

import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.data.local.BupasDatabase
import co.com.coexito.bupas.feature.ordercreation.data.remote.FakeOrderCreationApiService
import co.com.coexito.bupas.feature.ordercreation.data.remote.api.OrderCreationApiService
import co.com.coexito.bupas.feature.ordercreation.data.repository.OfflineCatalogRepositoryImpl
import co.com.coexito.bupas.feature.ordercreation.data.repository.OrderCreationRepositoryImpl
import co.com.coexito.bupas.feature.ordercreation.data.repository.RoomOrderCreationOutboxRepository
import co.com.coexito.bupas.domain.shared.OfflineCatalogRepository
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationOutboxRepository
import co.com.coexito.bupas.feature.ordercreation.domain.repository.OrderCreationRepository
import co.com.coexito.bupas.core.network.HttpTraceMonitor
import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class OrderCreationModule {

    @Binds
    @Singleton
    abstract fun bindOrderCreationRepository(
        impl: OrderCreationRepositoryImpl
    ): OrderCreationRepository

    @Binds
    @Singleton
    abstract fun bindOrderCreationOutboxRepository(
        impl: RoomOrderCreationOutboxRepository
    ): OrderCreationOutboxRepository

    @Binds
    @Singleton
    abstract fun bindOfflineCatalogRepository(
        impl: OfflineCatalogRepositoryImpl
    ): OfflineCatalogRepository

    companion object {
        @Provides
        @Singleton
        fun provideOrderCreationApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit,
            traceMonitor: HttpTraceMonitor
        ): OrderCreationApiService = if (environmentConfig.useFakeData) {
            FakeOrderCreationApiService(traceMonitor = traceMonitor)
        } else {
            retrofit.create(OrderCreationApiService::class.java)
        }

        @Provides
        @Singleton
        fun provideQueuedPickupOrderDao(database: BupasDatabase): QueuedPickupOrderDao =
            database.queuedPickupOrderDao()
    }
}
