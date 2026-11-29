package com.dalmuina.fraseafrase.di

import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseControls
import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Purchases of the debug build: the simulated system. No scope is needed, its state lives in a DataStore that is
 * already unique per process. The release source set declares its own `PurchaseModule`.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PurchaseModule {

    @Binds
    abstract fun bindEntitlementRepository(source: SimulatedPurchaseDataSource): EntitlementRepository

    @Binds
    abstract fun bindPurchaseRepository(source: SimulatedPurchaseDataSource): PurchaseRepository

    @Binds
    abstract fun bindSimulatedPurchaseControls(source: SimulatedPurchaseDataSource): SimulatedPurchaseControls
}
