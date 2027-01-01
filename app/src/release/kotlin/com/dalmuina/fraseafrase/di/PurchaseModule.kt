package com.dalmuina.fraseafrase.di

import com.dalmuina.fraseafrase.ForegroundActivityTracker
import com.dalmuina.fraseafrase.core.data.purchases.BillingGateway
import com.dalmuina.fraseafrase.core.data.purchases.ForegroundActivityProvider
import com.dalmuina.fraseafrase.core.data.purchases.OfflineFirstEntitlementRepository
import com.dalmuina.fraseafrase.core.data.purchases.OfflineFirstPurchaseRepository
import com.dalmuina.fraseafrase.core.data.purchases.PlayBillingGateway
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Purchases of the release build: Google Play Billing (ADR-0034). The debug source set declares its own module. */
@Module
@InstallIn(SingletonComponent::class)
abstract class PurchaseModule {

    @Binds
    abstract fun bindEntitlementRepository(source: OfflineFirstEntitlementRepository): EntitlementRepository

    @Binds
    abstract fun bindPurchaseRepository(source: OfflineFirstPurchaseRepository): PurchaseRepository

    @Binds
    abstract fun bindBillingGateway(source: PlayBillingGateway): BillingGateway

    @Binds
    abstract fun bindForegroundActivityProvider(source: ForegroundActivityTracker): ForegroundActivityProvider
}
