package co.com.coexito.bupas.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import co.com.coexito.bupas.core.common.SystemTimeProvider
import co.com.coexito.bupas.core.common.TimeProvider
import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.core.network.HttpTraceMonitor
import co.com.coexito.bupas.data.local.BupasDatabase
import co.com.coexito.bupas.data.local.FieldCollectionDraftDao
import co.com.coexito.bupas.data.local.FieldCollectionLocalDataSource
import co.com.coexito.bupas.data.local.RoomFieldCollectionLocalDataSource
import co.com.coexito.bupas.data.local.outbox.QueuedPickupOrderDao
import co.com.coexito.bupas.data.remote.FakeOrderApiService
import co.com.coexito.bupas.data.remote.FakeOrderCreationApiService
import co.com.coexito.bupas.data.remote.FakeOrderQueryApiService
import co.com.coexito.bupas.data.remote.api.OrderApiService
import co.com.coexito.bupas.data.remote.api.OrderCreationApiService
import co.com.coexito.bupas.data.remote.api.OrderQueryApiService
import co.com.coexito.bupas.data.repository.OrderCreationRepositoryImpl
import co.com.coexito.bupas.data.repository.OrderQueryRepositoryImpl
import co.com.coexito.bupas.data.repository.OrderRepositoryImpl
import co.com.coexito.bupas.data.repository.RoomOrderCreationOutboxRepository
import co.com.coexito.bupas.domain.repository.OrderCreationOutboxRepository
import co.com.coexito.bupas.domain.repository.OrderCreationRepository
import co.com.coexito.bupas.domain.repository.OrderQueryRepository
import co.com.coexito.bupas.domain.repository.OrderRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class OrderModule {

    @Binds
    @Singleton
    abstract fun bindOrderRepository(
        impl: OrderRepositoryImpl
    ): OrderRepository

    @Binds
    @Singleton
    abstract fun bindOrderCreationRepository(
        impl: OrderCreationRepositoryImpl
    ): OrderCreationRepository

    @Binds
    @Singleton
    abstract fun bindOrderQueryRepository(
        impl: OrderQueryRepositoryImpl
    ): OrderQueryRepository

    @Binds
    @Singleton
    abstract fun bindOrderCreationOutboxRepository(
        impl: RoomOrderCreationOutboxRepository
    ): OrderCreationOutboxRepository

    @Binds
    @Singleton
    abstract fun bindTimeProvider(
        impl: SystemTimeProvider
    ): TimeProvider

    @Binds
    @Singleton
    abstract fun bindFieldCollectionLocalDataSource(
        impl: RoomFieldCollectionLocalDataSource
    ): FieldCollectionLocalDataSource

    companion object {
        @Provides
        @Singleton
        fun provideOrderApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit
        ): OrderApiService {
            return if (environmentConfig.useFakeData) {
                FakeOrderApiService()
            } else {
                retrofit.create(OrderApiService::class.java)
            }
        }

        @Provides
        @Singleton
        fun provideOrderCreationApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit,
            traceMonitor: HttpTraceMonitor
        ): OrderCreationApiService {
            return if (environmentConfig.useFakeData) {
                FakeOrderCreationApiService(traceMonitor = traceMonitor)
            } else {
                retrofit.create(OrderCreationApiService::class.java)
            }
        }

        @Provides
        @Singleton
        fun provideOrderQueryApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit
        ): OrderQueryApiService {
            return if (environmentConfig.useFakeData) {
                FakeOrderQueryApiService()
            } else {
                retrofit.create(OrderQueryApiService::class.java)
            }
        }

        @Provides
        @Singleton
        fun provideBupasDatabase(
            @ApplicationContext context: Context
        ): BupasDatabase {
            return Room.databaseBuilder(
                context,
                BupasDatabase::class.java,
                BupasDatabase.DATABASE_NAME
            )
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(*BupasDatabase.MIGRATIONS)
                .build()
        }

        @Provides
        @Singleton
        fun provideFieldCollectionDraftDao(
            database: BupasDatabase
        ): FieldCollectionDraftDao = database.fieldCollectionDraftDao()

        @Provides
        @Singleton
        fun provideQueuedPickupOrderDao(
            database: BupasDatabase
        ): QueuedPickupOrderDao = database.queuedPickupOrderDao()
    }
}
