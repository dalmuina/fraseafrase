package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class FakePurchaseRepositoryTest {

    // Design D6: by default there are no offers and the purchase completes with the requested ids.
    @Test
    fun `given a fresh fake when querying offers and purchasing then defaults are returned`() = runTest {
        // Given
        val fake = FakePurchaseRepository()
        val requested = setOf(PackId("0001"), PackId("0002"))

        // When
        val offers = fake.offers(requested)
        val purchase = fake.purchase(requested)

        // Then
        offers shouldBe OffersResult.Available(emptyList())
        purchase shouldBe PurchaseResult.Completed(requested)
    }

    // Design D6: offers and purchase results are configurable.
    @Test
    fun `given configured results when querying offers and purchasing then they are returned`() = runTest {
        // Given
        val fake = FakePurchaseRepository()
        fake.offersResult = OffersResult.PurchasesUnavailable
        fake.purchaseResult = { PurchaseResult.Error }

        // When
        val offers = fake.offers(setOf(PackId("0001")))
        val purchase = fake.purchase(setOf(PackId("0001")))

        // Then
        offers shouldBe OffersResult.PurchasesUnavailable
        purchase shouldBe PurchaseResult.Error
    }

    // Design D6: every purchased set is recorded, in order.
    @Test
    fun `given several purchases when purchasing then each purchased set is recorded in order`() = runTest {
        // Given
        val fake = FakePurchaseRepository()
        val first = setOf(PackId("0001"))
        val second = setOf(PackId("0002"), PackId("0003"))

        // When
        fake.purchase(first)
        fake.purchase(second)

        // Then
        fake.purchasedSets shouldBe listOf(first, second)
    }
}
