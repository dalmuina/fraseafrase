package com.dalmuina.fraseafrase.core.data.purchases

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.cash.turbine.test
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackOffer
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SimulatedPurchaseDataSourceTest {

    @TempDir
    lateinit var tempDir: File

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")

    private val cacheUnlocked = stringSetPreferencesKey("cache_unlocked")
    private val cachePending = stringSetPreferencesKey("cache_pending")

    // Real DataStore on a real file, with Okio storage: the default `File` storage cannot rename over an existing file
    // in JVM tests on Windows, so it fails on the second write.
    private fun TestScope.newStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(tempDir, "simulated_purchases.preferences_pb").toOkioPath()
        },
        scope = backgroundScope,
    )

    private fun TestScope.newSource(store: DataStore<Preferences> = newStore()) =
        SimulatedPurchaseDataSource(dataStore = store, dispatcher = UnconfinedTestDispatcher(testScheduler))

    // Scenario: Primera ejecución (spec: pack-purchases)
    @Test
    fun `given no stored data when reading entitlements then nothing is unlocked or pending`() = runTest {
        // Given
        val source = newSource()

        // When
        val entitlements = source.entitlements.first()

        // Then
        entitlements shouldBe Entitlements.NONE
    }

    // Scenario: Almacén de compras ilegible (spec: pack-purchases)
    @Test
    fun `given an unreadable store when reading entitlements then nothing is unlocked or pending`() = runTest {
        // Given
        val source = newSource(UnreadableStore)

        // When
        val entitlements = source.entitlements.first()

        // Then
        entitlements shouldBe Entitlements.NONE
    }

    // Scenario: Datos de compras inconsistentes (spec: pack-purchases)
    @Test
    fun `given a blank id and a pack both unlocked and pending when reading then data is sanitized`() = runTest {
        // Given
        val store = newStore()
        store.edit {
            it[cacheUnlocked] = setOf("p1", " ")
            it[cachePending] = setOf("p1", "")
        }

        // When
        val entitlements = newSource(store).entitlements.first()

        // Then
        entitlements shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
    }

    // Scenario: Datos de compras inconsistentes (spec: pack-purchases; design D2, value of another type)
    @Test
    fun `given a stored value of another type when reading entitlements then it counts as absent`() = runTest {
        // Given
        val store = newStore()
        store.edit { it[stringPreferencesKey("cache_unlocked")] = "p1" }

        // When
        val entitlements = newSource(store).entitlements.first()

        // Then
        entitlements shouldBe Entitlements.NONE
    }

    // Scenario: Oferta de dos paquetes (spec: pack-purchases)
    @Test
    fun `given purchases available when asking offers for two packs then each is priced at 990000 EUR micros`() =
        runTest {
            // Given
            val source = newSource()

            // When
            val result = source.offers(setOf(p1, p2))

            // Then
            result shouldBe OffersResult.Available(
                listOf(PackOffer(p1, Price(990_000, "EUR")), PackOffer(p2, Price(990_000, "EUR"))),
            )
        }

    // Scenario: Oferta sin compras disponibles (spec: pack-purchases)
    @Test
    fun `given purchases unavailable when asking offers then purchases are unavailable`() = runTest {
        // Given
        val source = newSource()
        source.setPurchasesAvailable(false)

        // When
        val result = source.offers(setOf(p1))

        // Then
        result shouldBe OffersResult.PurchasesUnavailable
    }

    // Scenario: Oferta sin compras disponibles (design D2, unreadable availability)
    @Test
    fun `given an unreadable store when asking offers then purchases are unavailable`() = runTest {
        // Given
        val source = newSource(UnreadableStore)

        // When
        val result = source.offers(setOf(p1))

        // Then
        result shouldBe OffersResult.PurchasesUnavailable
    }

    // Scenario: Compra completada de dos paquetes (spec: pack-purchases)
    @Test
    fun `given the complete outcome when buying two packs then both are unlocked`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.COMPLETE)

        // When
        val result = source.purchase(setOf(p1, p2))

        // Then
        result shouldBe PurchaseResult.Completed(setOf(p1, p2))
        source.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1, p2), pending = emptySet())
    }

    // Scenario: Compra pendiente (spec: pack-purchases)
    @Test
    fun `given the pending outcome when buying a pack then it is pending and not unlocked`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.PENDING)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.Pending(setOf(p1))
        source.entitlements.first() shouldBe Entitlements(unlocked = emptySet(), pending = setOf(p1))
    }

    // Scenario: Compra cancelada (spec: pack-purchases)
    @Test
    fun `given the cancel outcome when buying a pack then it is cancelled and nothing changes`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.CANCEL)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.Cancelled
        source.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Compra fallida (spec: pack-purchases)
    @Test
    fun `given the fail outcome when buying a pack then it is an error and nothing changes`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.FAIL)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.Error
        source.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Compra con un paquete ya desbloqueado (spec: pack-purchases)
    @Test
    fun `given an unlocked pack when buying it with another then it is already owned`() = runTest {
        // Given
        val source = newSource()
        source.purchase(setOf(p1))

        // When
        val result = source.purchase(setOf(p1, p2))

        // Then
        result shouldBe PurchaseResult.AlreadyOwned
        source.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
    }

    // Scenario: Compra con un paquete pendiente (spec: pack-purchases)
    @Test
    fun `given a pending pack when buying it then it is already owned and stays pending`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.PENDING)
        source.purchase(setOf(p1))
        source.setNextOutcome(SimulatedOutcome.COMPLETE)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.AlreadyOwned
        source.entitlements.first() shouldBe Entitlements(unlocked = emptySet(), pending = setOf(p1))
    }

    // Scenario: Compra con un paquete ya desbloqueado (design D2 rule 3: the store counts, not only the cache)
    @Test
    fun `given a pack known only by the store when buying it then it is already owned`() = runTest {
        // Given
        val store = newStore()
        store.edit { it[stringSetPreferencesKey("store_unlocked")] = setOf("p1") }
        val source = newSource(store)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.AlreadyOwned
        source.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Compra vacía (spec: pack-purchases)
    @Test
    fun `given no packs when buying then it is an error and nothing changes`() = runTest {
        // Given
        val source = newSource()

        // When
        val result = source.purchase(emptySet())

        // Then
        result shouldBe PurchaseResult.Error
        source.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Compra sin compras disponibles (spec: pack-purchases)
    @Test
    fun `given purchases unavailable when buying a pack then purchases are unavailable`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.COMPLETE)
        source.setPurchasesAvailable(false)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.PurchasesUnavailable
        source.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Compra con el almacén ilegible (spec: pack-purchases)
    @Test
    fun `given an unreadable store when buying a pack then it is an error`() = runTest {
        // Given
        val source = newSource(UnreadableStore)

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.Error
    }

    // Scenario: Emisión tras una compra (spec: pack-purchases)
    @Test
    fun `given an observer when buying a pack then it receives empty entitlements and then the unlocked pack`() =
        runTest {
            // Given
            val source = newSource()

            source.entitlements.test {
                awaitItem() shouldBe Entitlements.NONE

                // When
                source.purchase(setOf(p1))

                // Then
                awaitItem() shouldBe Entitlements(unlocked = setOf(p1), pending = emptySet())
                source.setNextOutcome(SimulatedOutcome.FAIL)
                expectNoEvents()
            }
        }

    // Scenario: Valores iniciales del simulado (spec: pack-purchases)
    @Test
    fun `given no stored data when buying a pack then the purchase completes`() = runTest {
        // Given
        val source = newSource()

        // When
        val result = source.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.Completed(setOf(p1))
    }

    // Scenario: Resultado configurado en dos compras (spec: pack-purchases)
    @Test
    fun `given the pending outcome when buying twice then both purchases stay pending`() = runTest {
        // Given
        val source = newSource()
        source.setNextOutcome(SimulatedOutcome.PENDING)

        // When
        val first = source.purchase(setOf(p1))
        val second = source.purchase(setOf(p2))

        // Then
        first shouldBe PurchaseResult.Pending(setOf(p1))
        second shouldBe PurchaseResult.Pending(setOf(p2))
        source.entitlements.first() shouldBe Entitlements(unlocked = emptySet(), pending = setOf(p1, p2))
    }

    private object UnreadableStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("unreadable") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            throw IOException("unreadable")
    }
}
