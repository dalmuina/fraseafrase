package com.dalmuina.fraseafrase

import com.dalmuina.fraseafrase.core.data.purchases.SimulatedOutcome
import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseControls
import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import javax.inject.Inject

/**
 * Wiring test of the debug build's purchase module (add-mock-purchases design.md D4), on the real graph. It runs on the
 * device's real DataStore, which keeps its state between runs: each run buys its own pack.
 */
@HiltAndroidTest
class PurchaseWiringTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var entitlementRepository: EntitlementRepository

    @Inject
    lateinit var purchaseRepository: PurchaseRepository

    @Inject
    lateinit var controls: SimulatedPurchaseControls

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    // Scenario: "Variante debug" (pack-purchases)
    @Test
    fun givenDebugGraph_whenResolvingPurchasePorts_thenAllAreTheSimulatedSystem() {
        assertTrue(entitlementRepository is SimulatedPurchaseDataSource)
        assertTrue(purchaseRepository is SimulatedPurchaseDataSource)
        assertTrue(controls is SimulatedPurchaseDataSource)
    }

    // Scenario: "Variante debug" (pack-purchases): both ports work on the same store.
    @Test
    fun givenDebugGraph_whenBuyingThroughOnePort_thenTheEntitlementsShowIt() = runBlocking {
        val packId = PackId("wiring-${UUID.randomUUID()}")
        controls.setPurchasesAvailable(true)
        controls.setNextOutcome(SimulatedOutcome.COMPLETE)

        val result = purchaseRepository.purchase(setOf(packId))

        assertEquals(PurchaseResult.Completed(setOf(packId)), result)
        assertTrue(packId in entitlementRepository.entitlements.first().unlocked)
    }
}
