package com.dalmuina.fraseafrase.debug

import com.dalmuina.fraseafrase.core.data.purchases.SimulatedOutcome
import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseControls
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import javax.inject.Inject

/** Debug-only commands to unlock and refund a pack in the simulated purchase system. */
class DebugPackCommands @Inject constructor(
    private val controls: SimulatedPurchaseControls,
    private val purchases: PurchaseRepository,
    private val entitlements: EntitlementRepository,
) {

    /** Runs [action] on [pack]; a missing or blank pack and an unknown action are ignored. */
    suspend fun handle(action: String?, pack: String?) {
        if (pack.isNullOrBlank()) return
        when (action) {
            UNLOCK -> unlock(PackId(pack))
            REFUND -> refund(PackId(pack))
        }
    }

    private suspend fun unlock(packId: PackId) {
        controls.setNextOutcome(SimulatedOutcome.COMPLETE)
        purchases.purchase(setOf(packId))
    }

    private suspend fun refund(packId: PackId) {
        controls.refund(packId)
        entitlements.refresh()
    }

    private companion object {
        const val UNLOCK = "com.dalmuina.fraseafrase.debug.UNLOCK_PACK"
        const val REFUND = "com.dalmuina.fraseafrase.debug.REFUND_PACK"
    }
}
