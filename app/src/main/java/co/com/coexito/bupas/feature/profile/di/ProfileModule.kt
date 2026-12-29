package co.com.coexito.bupas.feature.profile.di

import co.com.coexito.bupas.feature.profile.data.local.DataStoreThemeLocalDataSource
import co.com.coexito.bupas.feature.profile.data.local.ThemeLocalDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ThemeModule {

    @Binds
    @Singleton
    abstract fun bindThemeLocalDataSource(
        impl: DataStoreThemeLocalDataSource
    ): ThemeLocalDataSource
}
