package co.com.coexito.bupas.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.core.security.PasswordEncryptor
import co.com.coexito.bupas.core.security.RsaPasswordEncryptor
import co.com.coexito.bupas.data.local.DataStoreSessionLocalDataSource
import co.com.coexito.bupas.data.local.SessionLocalDataSource
import co.com.coexito.bupas.data.remote.AuthApiService
import co.com.coexito.bupas.data.remote.FakeAuthApiService
import co.com.coexito.bupas.data.repository.AuthRepositoryImpl
import co.com.coexito.bupas.domain.repository.AuthRepository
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
abstract class AuthModule {

    @Binds
    @Singleton
    abstract fun bindSessionLocalDataSource(
        impl: DataStoreSessionLocalDataSource
    ): SessionLocalDataSource

    @Binds
    @Singleton
    abstract fun bindPasswordEncryptor(
        impl: RsaPasswordEncryptor
    ): PasswordEncryptor

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    companion object {
        private const val SESSION_PREFERENCES_NAME = "bupas_session_preferences"

        /**
         * Conecta el flujo de autenticación móvil directamente al mismo endpoint de
         * `BupasBackend` (`/v2/login`, `/v2/verify-2fa`, `/v2/logout`, `/v2/forgot-password`,
         * `/v2/reset-password`, `/v2/refresh`) consumido por `BupasFrontend`.
         */
        @Provides
        @Singleton
        fun provideAuthApiService(
            environmentConfig: EnvironmentConfig,
            retrofit: Retrofit
        ): AuthApiService {
            return if (environmentConfig.useFakeData) {
                FakeAuthApiService()
            } else {
                retrofit.create(AuthApiService::class.java)
            }
        }

        @Provides
        @Singleton
        fun provideSessionDataStore(
            @ApplicationContext context: Context
        ): DataStore<Preferences> {
            return PreferenceDataStoreFactory.create(
                produceFile = { context.preferencesDataStoreFile(SESSION_PREFERENCES_NAME) }
            )
        }
    }
}
