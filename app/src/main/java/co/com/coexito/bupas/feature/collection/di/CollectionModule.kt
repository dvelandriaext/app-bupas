package co.com.coexito.bupas.feature.collection.di

import co.com.coexito.bupas.core.common.SystemTimeProvider
import co.com.coexito.bupas.core.common.TimeProvider
import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.data.local.BupasDatabase
import co.com.coexito.bupas.data.local.FieldCollectionDraftDao
import co.com.coexito.bupas.data.remote.FakeOrderApiService
import co.com.coexito.bupas.data.remote.api.OrderApiService
import co.com.coexito.bupas.feature.collection.data.local.FieldCollectionLocalDataSource
import co.com.coexito.bupas.feature.collection.data.local.RoomFieldCollectionLocalDataSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class CollectionModule {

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
        ): OrderApiService = if (environmentConfig.useFakeData) {
            FakeOrderApiService()
        } else {
            retrofit.create(OrderApiService::class.java)
        }

        @Provides
        @Singleton
        fun provideFieldCollectionDraftDao(database: BupasDatabase): FieldCollectionDraftDao =
            database.fieldCollectionDraftDao()
    }
}
