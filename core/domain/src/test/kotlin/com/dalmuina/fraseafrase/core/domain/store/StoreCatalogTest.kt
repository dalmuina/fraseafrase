package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StoreCatalogTest {

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val forSale = StorePackStatus.ForSale(Price(amountMicros = 990_000, currencyCode = "EUR"))

    // Scenario: Total de dos paquetes
    @Test
    fun `given two packs for sale when both are selected then the total adds their prices`() {
        // Given
        val catalog = catalogOf(p1 to forSale, p2 to forSale)

        // When
        val total = catalog.totalOf(setOf(p1, p2))

        // Then
        total shouldBe Price(amountMicros = 1_980_000, currencyCode = "EUR")
    }

    // Scenario: Sin selección el botón está deshabilitado
    @Test
    fun `given a pack for sale when nothing is selected then the total is zero in its currency`() {
        // Given
        val catalog = catalogOf(p1 to forSale)

        // When
        val total = catalog.totalOf(emptySet())

        // Then
        total shouldBe Price(amountMicros = 0, currencyCode = "EUR")
    }

    // Design D2: only packs for sale add to the total
    @Test
    fun `given a selected pack that is not for sale when totalling then it does not add`() {
        // Given
        val catalog = catalogOf(p1 to forSale, p2 to StorePackStatus.Owned)

        // When
        val total = catalog.totalOf(setOf(p1, p2))

        // Then
        total shouldBe Price(amountMicros = 990_000, currencyCode = "EUR")
    }

    // Design D2: without packs for sale there is no total
    @Test
    fun `given no pack for sale when totalling then there is no total`() {
        // Given
        val catalog = catalogOf(p1 to StorePackStatus.Owned, p2 to StorePackStatus.NotForSale)

        // When
        val total = catalog.totalOf(emptySet())

        // Then
        total.shouldBeNull()
    }

    private fun catalogOf(vararg packs: Pair<PackId, StorePackStatus>) = StoreCatalog(
        packs = packs.map { (id, status) -> StorePack(id, id.value, "", emptyList(), status) },
        purchasesAvailable = true,
    )
}
