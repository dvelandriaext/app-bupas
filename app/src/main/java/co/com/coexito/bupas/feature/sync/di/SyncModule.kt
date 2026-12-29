package co.com.coexito.bupas.feature.sync.di

import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.data.local.BupasDatabase
import co.com.coexito.bupas.domain.shared.UserSessionProvider
import co.com.coexito.bupas.data.local.sync.CommercialCatalogDao
import co.com.coexito.bupas.data.local.sync.CustomerSyncDao
import co.com.coexito.bupas.data.local.sync.PricingSyncDao
import co.com.coexito.bupas.feature.sync.data.local.RoomSyncLocalTransactionRunner
import co.com.coexito.bupas.feature.sync.data.local.SyncLocalTransactionRunner
import co.com.coexito.bupas.data.local.sync.SyncMetadataDao
import co.com.coexito.bupas.feature.sync.data.remote.FakeInitialSyncApiService
import co.com.coexito.bupas.feature.sync.data.remote.api.InitialSyncApiService
import co.com.coexito.bupas.feature.sync.data.InitialSyncEngine
import co.com.coexito.bupas.feature.sync.data.SyncResourceHandler
import co.com.coexito.bupas.feature.sync.data.handlers.AddressSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.BranchSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.ClassificationTypeSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.CustomerSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.DevolutionTypeSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.DriverOrderSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.OrderTypeSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.PriceListSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.ReferencePriceListSyncHandler
import co.com.coexito.bupas.feature.sync.data.handlers.ReferenceSyncHandler
import co.com.coexito.bupas.feature.sync.domain.repository.InitialSyncRepository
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
            sessionProvider: UserSessionProvider,
            json: Json
        ): InitialSyncApiService {
            return if (environmentConfig.useFakeData) {
                FakeInitialSyncApiService(
                    sessionProvider = sessionProvider,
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
