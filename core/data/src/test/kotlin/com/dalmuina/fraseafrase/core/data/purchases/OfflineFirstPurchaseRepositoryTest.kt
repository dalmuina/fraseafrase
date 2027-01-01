package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.dalmuina.fraseafrase.core.data.catalog.AssetPackDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstPurchaseRepositoryTest {

    @TempDir
    lateinit var tempDir: File

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val both = setOf(p1, p2)
    private val gateway = FakeBillingGateway()
    private val activity = mockk<Activity>()
    private var currentActivity: Activity? = activity

    private val registry = listOf("p1", "p2").joinToString(prefix = "[", postfix = "]") { id ->
        """{ "id": "$id", "blocks": ["1000"], "productId": "pack_$id", "nameKey": "n", "descriptionKey": "d" }"""
    }

    private lateinit var cache: DataStoreEntitlementDataSource
    private lateinit var delivery: PurchaseDelivery

    private fun TestScope.newStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(tempDir, "entitlements.preferences_pb").toOkioPath()
        },
        scope = backgroundScope,
    )

    private fun TestScope.repository(): OfflineFirstPurchaseRepository {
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
        delivery = PurchaseDelivery(gateway, billing, cache, backgroundScope)
        runCurrent()
        gateway.products = listOf(PlayProduct("pack_p1", 1_000_000, "EUR"), PlayProduct("pack_p2", 2_000_000, "EUR"))
        return OfflineFirstPurchaseRepository(billing, cache, delivery) { currentActivity }
    }

    private fun purchased(vararg products: String, state: PurchaseState = PurchaseState.PURCHASED) =
        PlayPurchase(products.toList(), state, isAcknowledged = true, token = "t-${products.joinToString()}")

    private fun assertGuardFree() {
        delivery.tryStartFlow() shouldBe true
        delivery.releaseFlow()
    }

    // Scenario: offers delegate to Play
    @Test
    fun `given products in Play when asking offers then they are returned`() = runTest {
        // Given
        val repository = repository()

        // When
        val result = repository.offers(both)

        // Then
        (result as OffersResult.Available).offers.map { it.packId }.toSet() shouldBe both
    }

    // Scenario: Compra abandonada antes de lanzar el flujo (empty set)
    @Test
    fun `given no packs when purchasing then it is an error with no launch`() = runTest {
        // Given
        val repository = repository()

        // When
        val result = repository.purchase(emptySet())

        // Then
        result shouldBe PurchaseResult.Error
        gateway.launchCount shouldBe 0
        assertGuardFree()
    }

    // Scenario: Compra con Play no disponible
    @Test
    fun `given Play unavailable when purchasing then purchases are unavailable with no launch`() = runTest {
        // Given
        val repository = repository()
        gateway.connectResponse = BillingResponse.Unavailable

        // When
        val result = repository.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.PurchasesUnavailable
        gateway.launchCount shouldBe 0
        assertGuardFree()
    }

    // Scenario: Producto ya poseído (caché)
    @Test
    fun `given an unlocked pack when purchasing then it is already owned with no launch`() = runTest {
        // Given
        val repository = repository()
        cache.unlock(setOf(p1))

        // When
        val result = repository.purchase(both)

        // Then
        result shouldBe PurchaseResult.AlreadyOwned
        gateway.launchCount shouldBe 0
        assertGuardFree()
    }

    // Scenario: Producto ya poseído (caché, pendiente)
    @Test
    fun `given a pending pack when purchasing then it is already owned with no launch`() = runTest {
        // Given
        val repository = repository()
        cache.markPending(setOf(p2))

        // When
        val result = repository.purchase(both)

        // Then
        result shouldBe PurchaseResult.AlreadyOwned
        gateway.launchCount shouldBe 0
        assertGuardFree()
    }

    // Scenario: Compra de un paquete sin producto en Play
    @Test
    fun `given a pack without product in Play when purchasing then it is an error with no launch`() = runTest {
        // Given
        val repository = repository()
        gateway.products = listOf(PlayProduct("pack_p1", 1_000_000, "EUR"))

        // When
        val result = repository.purchase(both)

        // Then
        result shouldBe PurchaseResult.Error
        gateway.launchCount shouldBe 0
        assertGuardFree()
    }

    // Scenario: Compra sin pantalla en primer plano
    @Test
    fun `given no foreground activity when purchasing then it is an error with no launch`() = runTest {
        // Given
        val repository = repository()
        currentActivity = null

        // When
        val result = repository.purchase(setOf(p1))

        // Then
        result shouldBe PurchaseResult.Error
        gateway.launchCount shouldBe 0
        assertGuardFree()
    }

    private fun TestScope.startPurchase(repository: OfflineFirstPurchaseRepository, packs: Set<PackId> = both) =
        backgroundScope.async { repository.purchase(packs) }.also { runCurrent() }

    private fun TestScope.deliver(update: PurchasesUpdate) {
        gateway.emit(update)
        runCurrent()
    }

    // Scenarios: Un flujo para dos paquetes, Compra completada con Play
    @Test
    fun `given two packs when Play delivers the purchase then one flow completes with unlocked entitlements`() =
        runTest {
            // Given
            val repository = repository()
            val result = startPurchase(repository)

            // When
            deliver(PurchasesUpdate(BillingResponse.Ok, listOf(purchased("pack_p1", "pack_p2"))))

            // Then
            result.await() shouldBe PurchaseResult.Completed(both)
            gateway.launchCount shouldBe 1
            gateway.launchedProducts.single().map { it.productId }.toSet() shouldBe setOf("pack_p1", "pack_p2")
            cache.entitlements.first().unlocked shouldBe both
        }

    // Scenario: Compra pendiente con Play
    @Test
    fun `given a pending delivery when purchasing then the result is pending`() = runTest {
        // Given
        val repository = repository()
        val result = startPurchase(repository, setOf(p1))

        // When
        deliver(PurchasesUpdate(BillingResponse.Ok, listOf(purchased("pack_p1", state = PurchaseState.PENDING))))

        // Then
        result.await() shouldBe PurchaseResult.Pending(setOf(p1))
    }

    // Scenario: Compra cancelada en Play
    @Test
    fun `given the user cancels in Play when purchasing then the result is cancelled`() = runTest {
        // Given
        val repository = repository()
        val result = startPurchase(repository, setOf(p1))

        // When
        deliver(PurchasesUpdate(BillingResponse.UserCanceled, emptyList()))

        // Then
        result.await() shouldBe PurchaseResult.Cancelled
    }

    // Scenario: Producto ya poseído en Play
    @Test
    fun `given Play says item already owned when purchasing then the result is already owned`() = runTest {
        // Given
        val repository = repository()
        val result = startPurchase(repository, setOf(p1))

        // When
        deliver(PurchasesUpdate(BillingResponse.ItemAlreadyOwned, emptyList()))

        // Then
        result.await() shouldBe PurchaseResult.AlreadyOwned
    }

    // Scenario: Error de Play al comprar
    @Test
    fun `given Play fails when purchasing then the result is an error`() = runTest {
        // Given
        val repository = repository()
        val result = startPurchase(repository, setOf(p1))

        // When
        deliver(PurchasesUpdate(BillingResponse.Error, emptyList()))

        // Then
        result.await() shouldBe PurchaseResult.Error
    }

    // Scenario: Error de Play al comprar (el flujo no se lanza)
    @Test
    fun `given the launch is refused when purchasing then the mapped result is returned and the guard is free`() =
        runTest {
            // Given
            val repository = repository()
            gateway.launchResponse = BillingResponse.UserCanceled

            // When
            val result = repository.purchase(setOf(p1))

            // Then
            result shouldBe PurchaseResult.Cancelled
            assertGuardFree()
        }

    // Scenario: Segunda compra con la primera en curso
    @Test
    fun `given a purchase in progress when purchasing again then it is an error without a second launch`() = runTest {
        // Given
        val repository = repository()
        startPurchase(repository, setOf(p1))

        // When
        val second = repository.purchase(setOf(p2))

        // Then
        second shouldBe PurchaseResult.Error
        gateway.launchCount shouldBe 1
    }

    // Scenarios: Segunda compra tras abandonar la espera de la primera, Entrega tras abandonar la espera
    @Test
    fun `given the first wait cancelled when purchasing again then it is an error and the delivery still arrives`() =
        runTest {
            // Given
            val repository = repository()
            val first = startPurchase(repository, setOf(p1))
            first.cancel()
            runCurrent()

            // When
            val second = repository.purchase(setOf(p2))
            deliver(PurchasesUpdate(BillingResponse.Ok, listOf(purchased("pack_p1"))))

            // Then
            second shouldBe PurchaseResult.Error
            cache.entitlements.first().unlocked shouldBe setOf(p1)
            assertGuardFree()
        }

    // Scenario: Compra tras terminar la anterior
    @Test
    fun `given a finished purchase when purchasing again then a new flow is launched`() = runTest {
        // Given
        val repository = repository()
        val first = startPurchase(repository, setOf(p1))
        deliver(PurchasesUpdate(BillingResponse.UserCanceled, emptyList()))
        first.await()

        // When
        val second = startPurchase(repository, setOf(p1))
        deliver(PurchasesUpdate(BillingResponse.Ok, listOf(purchased("pack_p1"))))

        // Then
        second.await() shouldBe PurchaseResult.Completed(setOf(p1))
        gateway.launchCount shouldBe 2
    }

    // Scenario: Compra abandonada antes de lanzar el flujo
    @Test
    fun `given product details suspended when cancelling the wait then a new purchase launches a flow`() = runTest {
        // Given
        val repository = repository()
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        gateway.productDetailsGate = gate
        val first: Job = backgroundScope.async { repository.purchase(setOf(p1)) }
        runCurrent()
        first.cancel()
        runCurrent()
        gateway.productDetailsGate = null
        gateway.launchResponse = BillingResponse.UserCanceled

        // When
        repository.purchase(setOf(p1))

        // Then
        gateway.launchCount shouldBe 1
        cache.entitlements.first().unlocked shouldBe emptySet()
    }
}
