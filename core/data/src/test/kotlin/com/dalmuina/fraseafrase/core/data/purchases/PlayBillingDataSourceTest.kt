package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import com.dalmuina.fraseafrase.core.data.catalog.AssetPackDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackOffer
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayBillingDataSourceTest {

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val gateway = FakeBillingGateway()

    private val registry = listOf("p1", "p2").joinToString(prefix = "[", postfix = "]") { id ->
        """{ "id": "$id", "blocks": ["1000"], "productId": "pack_$id", "nameKey": "n", "descriptionKey": "d" }"""
    }

    private fun TestScope.dataSource() = PlayBillingDataSource(
        gateway = gateway,
        packs = AssetPackDataSource(
            read = mapOf("catalog/packs.json" to registry)::get,
            resolveText = { null },
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        ),
    )

    private fun product(id: String, micros: Long = 1_000_000, currency: String = "EUR") =
        PlayProduct(productId = id, priceMicros = micros, currencyCode = currency)

    // Scenario: Oferta con los precios de Play
    @Test
    fun `given play products when asking offers then each pack has the play price`() = runTest {
        // Given
        gateway.products = listOf(product("pack_p1", 1_290_000, "USD"), product("pack_p2", 120_000_000, "JPY"))

        // When
        val result = dataSource().offers(setOf(p1, p2))

        // Then
        result shouldBe OffersResult.Available(
            listOf(PackOffer(p1, Price(1_290_000, "USD")), PackOffer(p2, Price(120_000_000, "JPY"))),
        )
    }

    // Scenario: Producto que Play no devuelve
    @Test
    fun `given play returning only one product when asking offers then only that pack is offered`() = runTest {
        // Given
        gateway.products = listOf(product("pack_p1"))

        // When
        val result = dataSource().offers(setOf(p1, p2))

        // Then
        result shouldBe OffersResult.Available(listOf(PackOffer(p1, Price(1_000_000, "EUR"))))
    }

    // Scenario: Paquete fuera del registro
    @Test
    fun `given a pack outside the registry when asking offers then there are no entries`() = runTest {
        // Given
        gateway.products = listOf(product("pack_p1"))

        // When
        val result = dataSource().offers(setOf(PackId("px")))

        // Then
        result shouldBe OffersResult.Available(emptyList())
    }

    // Scenario: Oferta con Play no disponible (connect)
    @Test
    fun `given play not connecting when asking offers then purchases are unavailable`() = runTest {
        // Given
        gateway.connectResponse = BillingResponse.Unavailable

        // When
        val result = dataSource().offers(setOf(p1))

        // Then
        result shouldBe OffersResult.PurchasesUnavailable
    }

    // Scenario: Oferta con Play no disponible (productDetails)
    @Test
    fun `given play product details unavailable when asking offers then purchases are unavailable`() = runTest {
        // Given
        gateway.productDetailsResponse = BillingResponse.Unavailable

        // When
        val result = dataSource().offers(setOf(p1))

        // Then
        result shouldBe OffersResult.PurchasesUnavailable
    }

    // Design D3: another error yields an empty offer
    @Test
    fun `given play product details error when asking offers then the offer is empty`() = runTest {
        // Given
        gateway.productDetailsResponse = BillingResponse.Error

        // When
        val result = dataSource().offers(setOf(p1))

        // Then
        result shouldBe OffersResult.Available(emptyList())
    }

    // Design D3: empty set does not call Play
    @Test
    fun `given an empty set when asking offers then play is not called`() = runTest {
        // When
        val result = dataSource().offers(emptySet())

        // Then
        result shouldBe OffersResult.Available(emptyList())
        gateway.connectCount shouldBe 0
    }

    // Scenario: Un flujo para dos paquetes
    @Test
    fun `given products of two packs when launching then one flow carries both products`() = runTest {
        // Given
        gateway.products = listOf(product("pack_p1"), product("pack_p2"))
        val source = dataSource()
        val found = source.products(setOf(p1, p2)) as ProductsResult.Found

        // When
        val response = source.launch(mockk<Activity>(), found.products)

        // Then
        response shouldBe BillingResponse.Ok
        gateway.launchCount shouldBe 1
        gateway.launchedProducts.single().map { it.productId }.toSet() shouldBe setOf("pack_p1", "pack_p2")
    }

    // Scenario: Compra de un paquete sin producto en Play
    @Test
    fun `given a pack without play product when asking products then one is missing`() = runTest {
        // Given
        gateway.products = listOf(product("pack_p1"))

        // When
        val result = dataSource().products(setOf(p1, p2))

        // Then
        result shouldBe ProductsResult.Missing
    }

    // Scenario: Compra con Play no disponible (products)
    @Test
    fun `given play unavailable when asking products then they are unavailable`() = runTest {
        // Given
        gateway.connectResponse = BillingResponse.Unavailable

        // When
        val result = dataSource().products(setOf(p1))

        // Then
        result shouldBe ProductsResult.Unavailable
    }

    // Scenario: Compra con un producto desconocido
    @Test
    fun `given a purchase with an unknown product when querying purchases then only known packs are mapped`() =
        runTest {
            // Given
            gateway.purchases = listOf(
                PlayPurchase(listOf("pack_p1", "pack_p2", "other"), PurchaseState.PURCHASED, false, "tok"),
            )

            // When
            val (response, purchases) = dataSource().queryPurchases()

            // Then
            response shouldBe BillingResponse.Ok
            purchases shouldBe listOf(PackPurchase(setOf(p1, p2), PurchaseState.PURCHASED, false, "tok"))
        }

    // Design D3: acknowledge delegates
    @Test
    fun `given a token when acknowledging then the gateway confirms it`() = runTest {
        // When
        val response = dataSource().acknowledge("tok")

        // Then
        response shouldBe BillingResponse.Ok
        gateway.acknowledgedTokens shouldBe listOf("tok")
    }
}
