package com.dalmuina.fraseafrase.debug

import com.dalmuina.fraseafrase.core.data.purchases.SimulatedOutcome
import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseControls
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePurchaseRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DebugPackCommandsTest {

    private val debugPack = PackId("debug")
    private val fakeEntitlements = FakeEntitlementRepository()
    private val purchases = FakePurchaseRepository()
    private val controls = FakeSimulatedPurchaseControls()

    // As in the simulated system, a refund only reaches the entitlements when they are reconciled.
    private val reconcilingEntitlements = object : EntitlementRepository by fakeEntitlements {
        override suspend fun refresh() {
            fakeEntitlements.refresh()
            val current = fakeEntitlements.entitlements.value
            fakeEntitlements.setEntitlements(current.copy(unlocked = current.unlocked - controls.refunded))
        }
    }

    private val commands = DebugPackCommands(controls, purchases, reconcilingEntitlements)

    init {
        // A purchase only unlocks if the command forces the completed outcome first.
        controls.nextOutcome = SimulatedOutcome.FAIL
        purchases.purchaseResult = { ids ->
            if (controls.nextOutcome == SimulatedOutcome.COMPLETE) {
                fakeEntitlements.setEntitlements(Entitlements(unlocked = ids, pending = emptySet()))
                PurchaseResult.Completed(ids)
            } else {
                PurchaseResult.Error
            }
        }
    }

    private fun givenTheDebugPackUnlocked() {
        fakeEntitlements.setEntitlements(Entitlements(unlocked = setOf(debugPack), pending = emptySet()))
    }

    // Scenario: "Desbloquear por broadcast" (pack-purchases)
    @Test
    fun `given no unlocked pack when the unlock broadcast arrives then the pack is unlocked`() = runTest {
        commands.handle("com.dalmuina.fraseafrase.debug.UNLOCK_PACK", "debug")

        fakeEntitlements.entitlements.value.unlocked shouldBe setOf(debugPack)
    }

    // Scenario: "Reembolsar por broadcast" (pack-purchases)
    @Test
    fun `given an unlocked pack when the refund broadcast arrives then the pack is no longer unlocked`() = runTest {
        givenTheDebugPackUnlocked()

        commands.handle("com.dalmuina.fraseafrase.debug.REFUND_PACK", "debug")

        fakeEntitlements.entitlements.value.unlocked.shouldBeEmpty()
    }

    // Scenario: "Un broadcast sin paquete se ignora" (pack-purchases)
    @Test
    fun `given an unlocked pack when a refund broadcast without pack arrives then nothing changes`() = runTest {
        givenTheDebugPackUnlocked()

        commands.handle("com.dalmuina.fraseafrase.debug.REFUND_PACK", null)

        fakeEntitlements.entitlements.value.unlocked shouldBe setOf(debugPack)
        controls.refunded.shouldBeEmpty()
        fakeEntitlements.refreshCount shouldBe 0
    }

    // Scenario: "Un broadcast sin paquete se ignora" (pack-purchases)
    @Test
    fun `given a blank pack when the unlock broadcast arrives then nothing is purchased`() = runTest {
        commands.handle("com.dalmuina.fraseafrase.debug.UNLOCK_PACK", " ")

        purchases.purchasedSets.shouldBeEmpty()
    }

    // Design D10: an unknown action does nothing.
    @Test
    fun `given an unknown action when it arrives then nothing is purchased or refunded`() = runTest {
        commands.handle("com.dalmuina.fraseafrase.debug.OTHER", "debug")
        commands.handle(null, "debug")

        purchases.purchasedSets.shouldBeEmpty()
        controls.refunded.shouldBeEmpty()
    }

    private class FakeSimulatedPurchaseControls : SimulatedPurchaseControls {
        var nextOutcome = SimulatedOutcome.COMPLETE
        val refunded = mutableSetOf<PackId>()

        override suspend fun setNextOutcome(outcome: SimulatedOutcome) {
            nextOutcome = outcome
        }

        override suspend fun refund(packId: PackId) {
            refunded += packId
        }

        override suspend fun setPurchasesAvailable(available: Boolean) = Unit

        override suspend fun completePendingPurchases() = Unit

        override suspend fun clearCache() = Unit
    }
}
