package com.dalmuina.fraseafrase.di

import com.dalmuina.fraseafrase.core.data.purchases.UnavailablePurchaseDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Purchases of the release build: unavailable until Play Billing is integrated. The debug source set declares its own
 * `PurchaseModule`.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PurchaseModule {

    @Binds
    abstract fun bindEntitlementRepository(source: UnavailablePurchaseDataSource): EntitlementRepository

    @Binds
    abstract fun bindPurchaseRepository(source: UnavailablePurchaseDataSource): PurchaseRepository
}
