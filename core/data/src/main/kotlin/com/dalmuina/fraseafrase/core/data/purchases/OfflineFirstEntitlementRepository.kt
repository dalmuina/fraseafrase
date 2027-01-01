package com.dalmuina.fraseafrase.core.data.purchases

import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Entitlements read from the local cache and reconciled with Play on demand (ADR-0034). */
class OfflineFirstEntitlementRepository @Inject constructor(
    private val gateway: BillingGateway,
    private val billing: PlayBillingDataSource,
    private val cache: DataStoreEntitlementDataSource,
    private val delivery: PurchaseDelivery,
) : EntitlementRepository {

    override val entitlements: Flow<Entitlements> = cache.entitlements

    override suspend fun refresh() {
        delivery.withCacheLock {
            if (gateway.connect() != BillingResponse.Ok) return@withCacheLock
            val (response, purchases) = billing.queryPurchases()
            if (response != BillingResponse.Ok) return@withCacheLock
            val unlocked = purchases.filter { it.state == PurchaseState.PURCHASED }.flatMap { it.packs }.toSet()
            val pending = purchases.filter { it.state == PurchaseState.PENDING }.flatMap { it.packs }.toSet()
            cache.replace(Entitlements(unlocked = unlocked, pending = pending - unlocked))
            purchases
                .filter { it.state == PurchaseState.PURCHASED && !it.isAcknowledged }
                .forEach { delivery.acknowledgeWithRetry(it.token) }
        }
    }
}
