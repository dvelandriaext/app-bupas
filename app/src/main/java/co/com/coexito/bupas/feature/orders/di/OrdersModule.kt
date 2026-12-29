package co.com.coexito.bupas.feature.orders.di

import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.feature.orders.data.remote.FakeOrderQueryApiService
import co.com.coexito.bupas.feature.orders.data.remote.api.OrderQueryApiService
import co.com.coexito.bupas.feature.orders.data.repository.OrderQueryRepositoryImpl
import co.com.coexito.bupas.feature.orders.domain.repository.OrderQueryRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class OrdersModule {

    @Binds
    @Singleton
    abstract fun bindOrderQueryRepository(
        impl: OrderQueryRepositoryImpl
    ): OrderQueryRepository

    companion object {
        @Provides
        @Singleton
        fun provideOrderQueryApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit
        ): OrderQueryApiService = if (environmentConfig.useFakeData) {
            FakeOrderQueryApiService()
        } else {
            retrofit.create(OrderQueryApiService::class.java)
        }
    }
}
