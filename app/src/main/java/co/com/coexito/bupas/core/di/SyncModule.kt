package co.com.coexito.bupas.core.di

import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.data.local.BupasDatabase
import co.com.coexito.bupas.data.local.SessionLocalDataSource
import co.com.coexito.bupas.data.local.sync.CommercialCatalogDao
import co.com.coexito.bupas.data.local.sync.CustomerSyncDao
import co.com.coexito.bupas.data.local.sync.PricingSyncDao
import co.com.coexito.bupas.data.local.sync.RoomSyncLocalTransactionRunner
import co.com.coexito.bupas.data.local.sync.SyncLocalTransactionRunner
import co.com.coexito.bupas.data.local.sync.SyncMetadataDao
import co.com.coexito.bupas.data.remote.FakeInitialSyncApiService
import co.com.coexito.bupas.data.remote.api.InitialSyncApiService
import co.com.coexito.bupas.data.repository.OfflineCatalogRepositoryImpl
import co.com.coexito.bupas.data.sync.InitialSyncEngine
import co.com.coexito.bupas.data.sync.SyncResourceHandler
import co.com.coexito.bupas.data.sync.handlers.AddressSyncHandler
import co.com.coexito.bupas.data.sync.handlers.BranchSyncHandler
import co.com.coexito.bupas.data.sync.handlers.ClassificationTypeSyncHandler
import co.com.coexito.bupas.data.sync.handlers.CustomerSyncHandler
import co.com.coexito.bupas.data.sync.handlers.DevolutionTypeSyncHandler
import co.com.coexito.bupas.data.sync.handlers.DriverOrderSyncHandler
import co.com.coexito.bupas.data.sync.handlers.OrderTypeSyncHandler
import co.com.coexito.bupas.data.sync.handlers.PriceListSyncHandler
import co.com.coexito.bupas.data.sync.handlers.ReferencePriceListSyncHandler
import co.com.coexito.bupas.data.sync.handlers.ReferenceSyncHandler
import co.com.coexito.bupas.domain.repository.InitialSyncRepository
import co.com.coexito.bupas.domain.repository.OfflineCatalogRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.StringKey
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    @Singleton
    abstract fun bindSyncTransactionRunner(
        impl: RoomSyncLocalTransactionRunner
    ): SyncLocalTransactionRunner

    @Binds
    @Singleton
    abstract fun bindInitialSyncRepository(
        impl: InitialSyncEngine
    ): InitialSyncRepository

    @Binds
    @Singleton
    abstract fun bindOfflineCatalogRepository(
        impl: OfflineCatalogRepositoryImpl
    ): OfflineCatalogRepository

    @Binds
    @IntoMap
    @StringKey(BranchSyncHandler.RESOURCE_SUCURSALES)
    abstract fun bindBranchSyncHandler(impl: BranchSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(ClassificationTypeSyncHandler.RESOURCE_TIPOS_CLASIFICACION)
    abstract fun bindClassificationSyncHandler(impl: ClassificationTypeSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(OrderTypeSyncHandler.RESOURCE_TIPOS_ORDEN)
    abstract fun bindOrderTypeSyncHandler(impl: OrderTypeSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(DevolutionTypeSyncHandler.RESOURCE_TIPOS_DEVOLUCION)
    abstract fun bindDevolutionTypeSyncHandler(impl: DevolutionTypeSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(CustomerSyncHandler.RESOURCE_CLIENTES)
    abstract fun bindCustomerSyncHandler(impl: CustomerSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(AddressSyncHandler.RESOURCE_DIRECCIONES)
    abstract fun bindAddressSyncHandler(impl: AddressSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(PriceListSyncHandler.RESOURCE_LISTAS_PRECIO)
    abstract fun bindPriceListSyncHandler(impl: PriceListSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(ReferenceSyncHandler.RESOURCE_REFERENCIAS)
    abstract fun bindReferenceSyncHandler(impl: ReferenceSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(ReferencePriceListSyncHandler.RESOURCE_REFERENCIAS_LISTAS)
    abstract fun bindReferencePriceListSyncHandler(impl: ReferencePriceListSyncHandler): SyncResourceHandler

    @Binds
    @IntoMap
    @StringKey(DriverOrderSyncHandler.RESOURCE_ORDENES)
    abstract fun bindDriverOrderSyncHandler(impl: DriverOrderSyncHandler): SyncResourceHandler

    companion object {
        @Provides
        @Singleton
        fun provideInitialSyncApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit,
            sessionLocalDataSource: SessionLocalDataSource,
            json: Json
        ): InitialSyncApiService {
            return if (environmentConfig.useFakeData) {
                FakeInitialSyncApiService(
                    sessionLocalDataSource = sessionLocalDataSource,
                    json = json
                )
            } else {
                retrofit.create(InitialSyncApiService::class.java)
            }
        }

        @Provides
        @Singleton
        fun provideSyncMetadataDao(database: BupasDatabase): SyncMetadataDao =
            database.syncMetadataDao()

        @Provides
        @Singleton
        fun provideCommercialCatalogDao(database: BupasDatabase): CommercialCatalogDao =
            database.commercialCatalogDao()

        @Provides
        @Singleton
        fun provideCustomerSyncDao(database: BupasDatabase): CustomerSyncDao =
            database.customerSyncDao()

        @Provides
        @Singleton
        fun providePricingSyncDao(database: BupasDatabase): PricingSyncDao =
            database.pricingSyncDao()
    }
}
