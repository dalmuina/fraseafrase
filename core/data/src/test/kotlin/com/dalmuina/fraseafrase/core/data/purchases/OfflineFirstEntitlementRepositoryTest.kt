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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstEntitlementRepositoryTest {

    @TempDir
    lateinit var tempDir: File

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val gateway = FakeBillingGateway()

    private val registry = listOf("p1", "p2").joinToString(prefix = "[", postfix = "]") { id ->
        """{ "id": "$id", "blocks": ["1000"], "productId": "pack_$id", "nameKey": "n", "descriptionKey": "d" }"""
    }

    private lateinit var cache: DataStoreEntitlementDataSource

    private fun TestScope.newStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(tempDir, "entitlements.preferences_pb").toOkioPath()
        },
        scope = backgroundScope,
    )

    private fun TestScope.repository(): OfflineFirstEntitlementRepository {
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
        val delivery = PurchaseDelivery(gateway, billing, cache, backgroundScope)
        runCurrent()
        return OfflineFirstEntitlementRepository(gateway, billing, cache, delivery)
    }

    private fun purchase(
        product: String,
        state: PurchaseState = PurchaseState.PURCHASED,
        acknowledged: Boolean = true,
    ) = PlayPurchase(listOf(product), state, acknowledged, "t-$product")

    // Scenario: Restauración desde Play
    @Test
    fun `given a purchase in Play and an empty cache when refreshing then the pack is unlocked`() = runTest {
        // Given
        val repository = repository()
        gateway.purchases = listOf(purchase("pack_p1"))

        // When
        repository.refresh()

        // Then
        repository.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
    }

    // Scenario: Reembolso detectado al reconciliar
    @Test
    fun `given an unlocked pack refunded in Play when refreshing then the cache no longer unlocks it`() = runTest {
        // Given
        val repository = repository()
        cache.unlock(setOf(p1))
        gateway.purchases = emptyList()

        // When
        repository.refresh()

        // Then
        repository.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Restauración desde Play (pendiente)
    @Test
    fun `given a pending purchase in Play when refreshing then the pack is pending`() = runTest {
        // Given
        val repository = repository()
        gateway.purchases = listOf(purchase("pack_p2", PurchaseState.PENDING, acknowledged = false))

        // When
        repository.refresh()

        // Then
        repository.entitlements.first() shouldBe Entitlements(unlocked = emptySet(), pending = setOf(p2))
    }

    // Scenario: Reconciliación con una compra sin confirmar
    @Test
    fun `given an unacknowledged purchase when refreshing then it is acknowledged once`() = runTest {
        // Given
        val repository = repository()
        gateway.purchases = listOf(purchase("pack_p1", acknowledged = false), purchase("pack_p2"))

        // When
        repository.refresh()

        // Then
        gateway.acknowledgedTokens shouldBe listOf("t-pack_p1")
    }

    // Scenario: Compras que no se confirman
    @Test
    fun `given an acknowledgement that fails once when refreshing then it is retried and the cache is kept`() =
        runTest {
            // Given
            val repository = repository()
            gateway.purchases = listOf(purchase("pack_p1", acknowledged = false))
            gateway.failingAcknowledgements = 1

            // When
            repository.refresh()
            advanceUntilIdle()

            // Then
            gateway.acknowledgeCount shouldBe 2
            repository.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
        }

    // Scenario: Consulta fallida (conexión)
    @Test
    fun `given Play cannot connect when refreshing then the cache is untouched and nothing is thrown`() = runTest {
        // Given
        val repository = repository()
        cache.unlock(setOf(p1))
        gateway.connectResponse = BillingResponse.Unavailable
        gateway.purchases = emptyList()

        // When
        repository.refresh()

        // Then
        repository.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
    }

    // Scenario: Consulta fallida (consulta)
    @Test
    fun `given the query fails when refreshing then the cache is untouched and nothing is thrown`() = runTest {
        // Given
        val repository = repository()
        cache.unlock(setOf(p1))
        gateway.queryResponse = BillingResponse.Error
        gateway.purchases = emptyList()

        // When
        repository.refresh()

        // Then
        repository.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
    }

    // Scenario: Consulta fallida (caché ilegible)
    @Test
    fun `given an unreadable cache when refreshing then it does not throw`() = runTest {
        // Given
        File(tempDir, "entitlements.preferences_pb").writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        val repository = repository()
        gateway.purchases = listOf(purchase("pack_p1"))

        // When
        repository.refresh()

        // Then
        repository.entitlements.first() // reading must not throw either
    }

    // Scenario: Entrega durante una reconciliación
    @Test
    fun `given a delivery while the query is suspended when it resumes then the delivered pack stays unlocked`() =
        runTest {
            // Given
            val repository = repository()
            val gate = CompletableDeferred<Unit>()
            gateway.queryGate = gate
            gateway.purchases = emptyList()
            backgroundScope.launch { repository.refresh() }
            runCurrent()

            // When
            gateway.emit(PurchasesUpdate(BillingResponse.Ok, listOf(purchase("pack_p1"))))
            runCurrent()
            gate.complete(Unit)
            runCurrent()

            // Then
            repository.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
        }
}
