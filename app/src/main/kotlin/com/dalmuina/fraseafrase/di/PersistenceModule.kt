package com.dalmuina.fraseafrase.di

import android.content.Context
import com.dalmuina.fraseafrase.core.data.catalog.AssetPackDataSource
import com.dalmuina.fraseafrase.core.data.catalog.CatalogDatabase
import com.dalmuina.fraseafrase.core.data.catalog.RoomCatalogDataSource
import com.dalmuina.fraseafrase.core.data.catalog.createCatalogDatabase
import com.dalmuina.fraseafrase.core.data.di.ApplicationScope
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import com.dalmuina.fraseafrase.core.data.practice.PracticeDatabase
import com.dalmuina.fraseafrase.core.data.practice.RoomPracticeDataSource
import com.dalmuina.fraseafrase.core.data.practice.createPracticeDatabase
import com.dalmuina.fraseafrase.core.data.settings.DataStoreSettingsDataSource
import com.dalmuina.fraseafrase.core.domain.audio.PhrasePlayer
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogRepository
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.DeviceLocaleProvider
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.practice.PracticeRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterRepository
import com.dalmuina.fraseafrase.core.platform.AndroidDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.platform.TextToSpeechPlayer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/**
 * Cableado de la persistencia (ADR-0010: solo :app conoce las implementaciones). Cada puerto del dominio se enlaza con
 * su única fuente; la base de datos y el dispatcher de E/S son singletons.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PersistenceModule {

    @Binds
    abstract fun bindCatalogRepository(source: RoomCatalogDataSource): CatalogRepository

    @Binds
    abstract fun bindPackRepository(source: AssetPackDataSource): PackRepository

    @Binds
    abstract fun bindSettingsRepository(source: DataStoreSettingsDataSource): SettingsRepository

    @Binds
    abstract fun bindSourceFilterRepository(source: DataStoreSettingsDataSource): SourceFilterRepository

    @Binds
    abstract fun bindPracticeRepository(source: RoomPracticeDataSource): PracticeRepository

    @Binds
    abstract fun bindPhrasePlayer(player: TextToSpeechPlayer): PhrasePlayer

    @Binds
    abstract fun bindDeviceLocaleProvider(provider: AndroidDeviceLocaleProvider): DeviceLocaleProvider

    companion object {

        @Provides
        @Singleton
        fun providePracticeDatabase(@ApplicationContext context: Context): PracticeDatabase =
            createPracticeDatabase(context)

        @Provides
        @Singleton
        fun provideCatalogDatabase(@ApplicationContext context: Context): CatalogDatabase =
            createCatalogDatabase(context)

        @Provides
        fun provideDefaultSourceLocale(): DefaultSourceLocale = DefaultSourceLocale(LanguageTag("en-GB"))

        @Provides
        @IoDispatcher
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides
        @Singleton
        @ApplicationScope
        fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
