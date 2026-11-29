package com.dalmuina.fraseafrase.core.data.purchases

import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class UnavailablePurchaseDataSourceTest {

    private val source = UnavailablePurchaseDataSource()

    @Test
    fun `given the publication build when reading and reconciling then no pack is unlocked or pending`() = runTest {
        // Spec: pack-purchases "Derechos en publicación"
        // GIVEN la implementación de compras de la build de publicación
        // WHEN se leen los derechos y después se reconcilia
        val before = source.entitlements.first()
        source.refresh()
        val after = source.entitlements.first()

        // THEN no hay ningún paquete desbloqueado ni pendiente en ninguna de las dos lecturas
        before shouldBe Entitlements.NONE
        after shouldBe Entitlements.NONE
    }

    @Test
    fun `given the publication build when offering and purchasing p1 then both are unavailable`() = runTest {
        // Spec: pack-purchases "Oferta y compra en publicación"
        // GIVEN la implementación de compras de la build de publicación
        // WHEN se pide la oferta de `p1` y se compra `p1`
        val packIds = setOf(PackId("p1"))
        val offers = source.offers(packIds)
        val purchase = source.purchase(packIds)

        // THEN las dos devuelven "compras no disponibles"
        offers shouldBe OffersResult.PurchasesUnavailable
        purchase shouldBe PurchaseResult.PurchasesUnavailable
    }
}
