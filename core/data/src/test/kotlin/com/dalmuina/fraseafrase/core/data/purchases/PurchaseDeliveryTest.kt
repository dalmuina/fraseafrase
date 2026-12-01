package com.dalmuina.fraseafrase.core.data.purchases

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.dalmuina.fraseafrase.core.data.catalog.AssetPackDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PurchaseDeliveryTest {

    @TempDir
    lateinit var tempDir: File

    private val p1 = PackId("p1")
    private val gateway = FakeBillingGateway()

    private val registry = listOf("p1", "p2").joinToString(prefix = "[", postfix = "]") { id ->
        """{ "id": "$id", "blocks": ["1000"], "productId": "pack_$id", "nameKey": "n", "descriptionKey": "d" }"""
    }

    private fun TestScope.newStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(tempDir, "entitlements.preferences_pb").toOkioPath()
        },
        scope = backgroundScope,
    )

    private lateinit var cache: DataStoreEntitlementDataSource

    private fun TestScope.delivery(): PurchaseDelivery {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        cache = DataStoreEntitlementDataSource(dataStore = newStore(), dispatcher = dispatcher)
        val billing = PlayBillingDataSource(
            gateway = gateway,
            packs = AssetPackDataSource(
                read = mapOf("catalog/packs.json" to registry)::get,
                resolveText = { null },
                dispatcher = dispatcher,
            ),
        )
        return PurchaseDelivery(gateway, billing, cache, backgroundScope).also { runCurrent() }
    }

    private fun purchase(
        product: String,
        state: PurchaseState,
        acknowledged: Boolean = true,
        token: String = "t-$product",
    ) = PlayPurchase(listOf(product), state, acknowledged, token)

    private fun update(vararg purchases: PlayPurchase) = PurchasesUpdate(BillingResponse.Ok, purchases.toList())

    // Scenario: Entrega tras abandonar la espera
    @Test
    fun `given a purchased update with nobody waiting when delivered then the pack is unlocked in the cache`() =
        runTest {
            // Given
            delivery()

            // When
            gateway.emit(update(purchase("pack_p1", PurchaseState.PURCHASED)))
            runCurrent()

            // Then
            cache.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
        }

    // Scenario: Compra pendiente que se completa con la app abierta (pendiente)
    @Test
    fun `given a pending update when delivered then the pack is left pending`() = runTest {
        // Given
        delivery()

        // When
        gateway.emit(update(purchase("pack_p1", PurchaseState.PENDING, acknowledged = false)))
        runCurrent()

        // Then
        cache.entitlements.first() shouldBe Entitlements(unlocked = emptySet(), pending = setOf(p1))
    }

    // Scenario: Compra pendiente que se completa con la app abierta (completada)
    @Test
    fun `given a pending pack when it arrives as purchased then it becomes unlocked`() = runTest {
        // Given
        delivery()
        gateway.emit(update(purchase("pack_p1", PurchaseState.PENDING, acknowledged = false)))
        runCurrent()

        // When
        gateway.emit(update(purchase("pack_p1", PurchaseState.PURCHASED)))
        runCurrent()

        // Then
        cache.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
    }

    // Scenario: Compra con un producto desconocido
    @Test
    fun `given a purchase of an unknown product when delivered then nothing is stored`() = runTest {
        // Given
        delivery()

        // When
        gateway.emit(update(purchase("pack_unknown", PurchaseState.PURCHASED)))
        runCurrent()

        // Then
        cache.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Entrega tras abandonar la espera (la entrega se emite con la caché escrita y la guarda libre)
    @Test
    fun `given a flow in progress when delivered then delivered emits after the cache write and the guard is free`() =
        runTest {
            // Given
            val delivery = delivery()
            delivery.tryStartFlow() shouldBe true
            val seen = mutableListOf<Triple<DeliveredUpdate, Entitlements, Boolean>>()
            backgroundScope.launch {
                delivery.delivered.collect {
                    seen += Triple(it, cache.entitlements.first(), delivery.tryStartFlow())
                }
            }
            runCurrent()

            // When
            gateway.emit(update(purchase("pack_p1", PurchaseState.PURCHASED)))
            runCurrent()

            // Then
            seen.size shouldBe 1
            seen[0].first.response shouldBe BillingResponse.Ok
            seen[0].first.purchases.map { it.packs } shouldBe listOf(setOf(p1))
            seen[0].second shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
            seen[0].third shouldBe true
        }

    @Test
    fun `given a flow in progress when starting another then the guard refuses it`() = runTest {
        // Given
        val delivery = delivery()
        delivery.tryStartFlow() shouldBe true

        // Then
        delivery.tryStartFlow() shouldBe false
    }

    private val unacknowledged = purchase("pack_p1", PurchaseState.PURCHASED, acknowledged = false, token = "t1")

    // Scenario: Confirmación de una compra nueva
    @Test
    fun `given a purchased unacknowledged update when delivered then it is acknowledged once`() = runTest {
        // Given
        delivery()

        // When
        gateway.emit(update(unacknowledged))
        advanceTimeBy(ACK_WINDOW_MS)
        runCurrent()

        // Then
        gateway.acknowledgedTokens shouldBe listOf("t1")
    }

    // Scenario: Confirmación que falla dos veces
    @Test
    fun `given two failing acknowledgements when delivered then it retries at 0, 1000 and 3000 ms and stops`() =
        runTest {
            // Given
            gateway.failingAcknowledgements = 2
            delivery()

            // When
            gateway.emit(update(unacknowledged))
            runCurrent()

            // Then
            currentTime shouldBe 0
            gateway.acknowledgeCount shouldBe 1
            advanceTimeBy(RETRY_1_MS - 1)
            gateway.acknowledgeCount shouldBe 1
            advanceTimeBy(1)
            runCurrent()
            gateway.acknowledgeCount shouldBe 2
            advanceTimeBy(RETRY_2_MS - 1)
            gateway.acknowledgeCount shouldBe 2
            advanceTimeBy(1)
            runCurrent()
            currentTime shouldBe RETRY_1_MS + RETRY_2_MS
            gateway.acknowledgeCount shouldBe 3
            advanceTimeBy(ACK_WINDOW_MS)
            runCurrent()
            gateway.acknowledgeCount shouldBe 3
        }

    // Scenario: Confirmación que siempre falla
    @Test
    fun `given an acknowledgement that always fails when delivered then it tries 6 times and stays unlocked`() =
        runTest {
            // Given
            gateway.acknowledgeResponse = BillingResponse.Error
            delivery()

            // When
            gateway.emit(update(unacknowledged))
            advanceTimeBy(ACK_WINDOW_MS)
            runCurrent()

            // Then
            gateway.acknowledgeCount shouldBe 6
            cache.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
        }

    // Scenario: Compras que no se confirman
    @Test
    fun `given acknowledged or pending purchases when delivered then nothing is acknowledged`() = runTest {
        // Given
        delivery()

        // When
        gateway.emit(
            update(
                purchase("pack_p1", PurchaseState.PURCHASED, acknowledged = true, token = "t1"),
                purchase("pack_p2", PurchaseState.PENDING, acknowledged = false, token = "t2"),
            ),
        )
        advanceTimeBy(ACK_WINDOW_MS)
        runCurrent()

        // Then
        gateway.acknowledgeCount shouldBe 0
    }

    // Scenario: Confirmación que falla dos veces (un mismo token no se reintenta dos veces a la vez)
    @Test
    fun `given a token being retried when it is delivered again then it is not retried twice at once`() = runTest {
        // Given
        gateway.acknowledgeResponse = BillingResponse.Error
        delivery()
        gateway.emit(update(unacknowledged))
        runCurrent()

        // When
        gateway.emit(update(unacknowledged))
        advanceTimeBy(ACK_WINDOW_MS)
        runCurrent()

        // Then
        gateway.acknowledgeCount shouldBe 6
    }

    private companion object {
        const val RETRY_1_MS = 1_000L
        const val RETRY_2_MS = 2_000L
        const val ACK_WINDOW_MS = 60_000L
    }
}
