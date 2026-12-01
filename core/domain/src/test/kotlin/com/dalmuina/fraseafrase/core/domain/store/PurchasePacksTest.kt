package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePurchaseRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class PurchasePacksTest {

    private val ids = setOf(PackId("p1"), PackId("p2"))
    private val purchases = FakePurchaseRepository()
    private val entitlements = FakeEntitlementRepository()
    private val purchasePacks = PurchasePacks(purchases, entitlements)

    // Scenario: Compra de un paquete ya poseído
    @Test
    fun `given an already owned result when purchasing then entitlements are refreshed once`() = runTest {
        // Given
        purchases.purchaseResult = { PurchaseResult.AlreadyOwned }

        // When
        val result = purchasePacks(ids)

        // Then
        result shouldBe PurchaseResult.AlreadyOwned
        entitlements.refreshCount shouldBe 1
        purchases.purchasedSets shouldBe listOf(ids)
    }

    // Design D4: the port already updates the entitlements for any other result
    @Test
    fun `given any other result when purchasing then it is returned without refreshing`() = runTest {
        val others = listOf(
            PurchaseResult.Completed(ids),
            PurchaseResult.Pending(ids),
            PurchaseResult.Cancelled,
            PurchaseResult.Error,
            PurchaseResult.PurchasesUnavailable,
        )

        others.forEach { expected ->
            // Given
            purchases.purchaseResult = { expected }

            // When
            val result = purchasePacks(ids)

            // Then
            result shouldBe expected
        }
        entitlements.refreshCount shouldBe 0
    }
}
