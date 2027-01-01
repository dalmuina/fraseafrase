package com.dalmuina.fraseafrase.core.data.purchases

import com.dalmuina.fraseafrase.core.domain.purchases.PackId

/** Controls of the simulated purchase system, available only in the debug build. */
interface SimulatedPurchaseControls {
    /** Sets the outcome of every following purchase. */
    suspend fun setNextOutcome(outcome: SimulatedOutcome)

    /** Makes the simulated store reachable or unreachable. */
    suspend fun setPurchasesAvailable(available: Boolean)

    /** Unlocks every pending purchase, both in the simulated store and in the cache. */
    suspend fun completePendingPurchases()

    /** Makes the simulated store forget [packId]; the cache keeps it until the next reconciliation. */
    suspend fun refund(packId: PackId)

    /** Empties the cached entitlements, keeping what the simulated store recognizes. */
    suspend fun clearCache()
}
