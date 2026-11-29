package com.dalmuina.fraseafrase.core.data.purchases

/** Controls of the simulated purchase system, available only in the debug build. */
interface SimulatedPurchaseControls {
    /** Sets the outcome of every following purchase. */
    suspend fun setNextOutcome(outcome: SimulatedOutcome)

    /** Makes the simulated store reachable or unreachable. */
    suspend fun setPurchasesAvailable(available: Boolean)
}
