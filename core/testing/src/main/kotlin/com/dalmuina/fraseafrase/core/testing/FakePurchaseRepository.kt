package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult

/**
 * Fake of [PurchaseRepository] with configurable results.
 * [offersResult] is returned by [offers]; [purchaseResult] receives the requested ids and decides the result of
 * [purchase] (by default, [PurchaseResult.Completed] with those ids). Every set passed to [purchase] is recorded
 * in [purchasedSets], in call order.
 */
class FakePurchaseRepository : PurchaseRepository {

    /** Result returned by [offers]. By default, no offers. */
    var offersResult: OffersResult = OffersResult.Available(emptyList())

    /** Result computed by [purchase] from the requested ids. By default, completed with those ids. */
    var purchaseResult: (Set<PackId>) -> PurchaseResult = { PurchaseResult.Completed(it) }

    private val recordedPurchases = mutableListOf<Set<PackId>>()

    /** Every set of packs received by [purchase], in call order. */
    val purchasedSets: List<Set<PackId>> get() = recordedPurchases.toList()

    override suspend fun offers(packIds: Set<PackId>): OffersResult = offersResult

    override suspend fun purchase(packIds: Set<PackId>): PurchaseResult {
        recordedPurchases += packIds
        return purchaseResult(packIds)
    }
}
