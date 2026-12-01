package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import javax.inject.Inject

/**
 * Buys the given packs in a single purchase. An "already owned" result means the cached entitlements are
 * stale, so they are reconciled once; for any other result the purchase port keeps them up to date.
 */
class PurchasePacks @Inject constructor(
    private val purchaseRepository: PurchaseRepository,
    private val entitlementRepository: EntitlementRepository,
) {

    suspend operator fun invoke(ids: Set<PackId>): PurchaseResult {
        val result = purchaseRepository.purchase(ids)
        if (result == PurchaseResult.AlreadyOwned) entitlementRepository.refresh()
        return result
    }
}
