package co.com.coexito.bupas.app.di

import co.com.coexito.bupas.feature.collection.data.repository.OrderWorkflowRepositoryImpl
import co.com.coexito.bupas.feature.collection.domain.repository.FieldCollectionRepository
import co.com.coexito.bupas.feature.orders.domain.repository.AssignedOrdersRepository
import co.com.coexito.bupas.feature.certificate.domain.repository.ActaRespelRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class OrderWorkflowModule {

    @Binds
    @Singleton
    abstract fun bindAssignedOrdersRepository(
        impl: OrderWorkflowRepositoryImpl
    ): AssignedOrdersRepository

    @Binds
    @Singleton
    abstract fun bindFieldCollectionRepository(
        impl: OrderWorkflowRepositoryImpl
    ): FieldCollectionRepository

    @Binds
    @Singleton
    abstract fun bindActaRespelRepository(
        impl: OrderWorkflowRepositoryImpl
    ): ActaRespelRepository
}
