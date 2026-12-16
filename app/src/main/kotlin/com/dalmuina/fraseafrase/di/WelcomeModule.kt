package com.dalmuina.fraseafrase.di

import com.dalmuina.fraseafrase.core.data.settings.DataStoreWelcomeDataSource
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binding of the welcome state, apart from [PersistenceModule] so instrumented tests can replace it. */
@Module
@InstallIn(SingletonComponent::class)
abstract class WelcomeModule {

    @Binds
    abstract fun bindWelcomeRepository(source: DataStoreWelcomeDataSource): WelcomeRepository
}
