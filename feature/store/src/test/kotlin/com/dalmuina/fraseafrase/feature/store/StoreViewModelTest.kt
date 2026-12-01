package com.dalmuina.fraseafrase.feature.store

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainCatalogPhrasesForActiveLanguage
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackOffer
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.store.ObtainStoreCatalog
import com.dalmuina.fraseafrase.core.domain.store.PurchasePacks
import com.dalmuina.fraseafrase.core.domain.store.StorePackStatus
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import com.dalmuina.fraseafrase.core.testing.FakePurchaseRepository
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class StoreViewModelTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension()

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val p3 = PackId("p3")
    private val p4 = PackId("p4")

    private val price = Price(amountMicros = 990_000, currencyCode = "EUR")

    private val sampleIds = (1..10).map { "sample-$it" }

    private val packs = FakePackRepository()
    private val purchases = FakePurchaseRepository()
    private val entitlements = FakeEntitlementRepository()

    private fun givenPacks(ids: List<PackId>) {
        packs.registeredPacks = ids.map { Pack(it, it.value, sampleIds = sampleIds.map(::PhraseId)) }
        purchases.offersResult = OffersResult.Available(ids.map { PackOffer(it, price) })
    }

    private fun viewModel(purchaseRepository: PurchaseRepository = purchases): StoreViewModel {
        val esEs = LanguageTag("es-ES")
        val catalog = FakeCatalogRepository(CatalogLoadResult.Loaded(sampleIds.map { aCatalogPhrase(id = it) }))
        val sourceLanguage = ObtainSourceLanguage(FakeDeviceLocaleProvider(esEs), catalog, DefaultSourceLocale(esEs))
        return StoreViewModel(
            obtainStoreCatalog = ObtainStoreCatalog(
                packRepository = packs,
                purchaseRepository = purchaseRepository,
                entitlementRepository = entitlements,
                obtainActiveLanguage = ObtainActiveLanguage(FakeSettingsRepository(), sourceLanguage, catalog),
                obtainCatalogPhrases = ObtainCatalogPhrasesForActiveLanguage(sourceLanguage, catalog),
            ),
            purchasePacks = PurchasePacks(purchaseRepository, entitlements),
        )
    }

    private val StoreViewModel.loaded: StoreUiState.Loaded
        get() = uiState.value.shouldBeInstanceOf<StoreUiState.Loaded>()

    private fun StoreViewModel.statusOf(id: PackId): StorePackStatus = loaded.packs.single { it.id == id }.status

    private fun StoreViewModel.select(ids: List<PackId>) {
        ids.forEach { onAction(StoreAction.ToggleSelection(it)) }
    }

    private fun unlocked(id: PackId) = Entitlements(unlocked = setOf(id), pending = emptySet())

    // Scenario: Muestras plegadas al abrir
    @Test
    fun `given a pack with samples when the store opens then its samples are collapsed`() = runTest {
        givenPacks(listOf(p1))

        val viewModel = viewModel()

        viewModel.loaded.packs.single().samples shouldHaveSize 10
        viewModel.loaded.expanded.shouldBeEmpty()
    }

    // Scenario: Volver a plegar las muestras
    @Test
    fun `given expanded samples when toggling again then they are collapsed`() = runTest {
        givenPacks(listOf(p1))
        val viewModel = viewModel()
        viewModel.onAction(StoreAction.ToggleSamples(p1))
        viewModel.loaded.expanded shouldBe setOf(p1)

        viewModel.onAction(StoreAction.ToggleSamples(p1))

        viewModel.loaded.expanded.shouldBeEmpty()
    }

    // Scenario: Marcar y desmarcar un paquete
    @Test
    fun `given a pack for sale when checking and unchecking it then it is selected and then not`() = runTest {
        givenPacks(listOf(p1))
        val viewModel = viewModel()

        viewModel.select(listOf(p1))
        viewModel.loaded.selection shouldBe setOf(p1)
        viewModel.select(listOf(p1))

        viewModel.loaded.selection.shouldBeEmpty()
    }

    // Requirement: Selección de paquetes (only packs for sale can be selected)
    @Test
    fun `given an owned pack when toggling its selection then it is not selected`() = runTest {
        givenPacks(listOf(p1))
        entitlements.setEntitlements(unlocked(p1))
        val viewModel = viewModel()

        viewModel.select(listOf(p1))

        viewModel.loaded.selection.shouldBeEmpty()
    }

    // Scenario: Un paquete que se desbloquea sale de la selección
    @Test
    fun `given two selected packs when one is unlocked then it leaves the selection`() = runTest {
        givenPacks(listOf(p1, p2))
        val viewModel = viewModel()
        viewModel.select(listOf(p1, p2))

        entitlements.setEntitlements(unlocked(p1))

        viewModel.statusOf(p1) shouldBe StorePackStatus.Owned
        viewModel.loaded.selection shouldBe setOf(p2)

        // A refund does not bring the old selection back.
        entitlements.setEntitlements(Entitlements.NONE)

        viewModel.loaded.selection shouldBe setOf(p2)
    }

    // Scenario: Seleccionar todo
    @Test
    fun `given locked, owned and pending packs when selecting all then only the locked ones are selected`() = runTest {
        givenPacks(listOf(p1, p2, p3, p4))
        entitlements.setEntitlements(Entitlements(unlocked = setOf(p2), pending = setOf(p4)))
        val viewModel = viewModel()
        viewModel.loaded.canSelectAll.shouldBeTrue()

        viewModel.onAction(StoreAction.SelectAllLocked)

        viewModel.loaded.selection shouldBe setOf(p1, p3)
    }

    // Scenario: Sin paquetes bloqueados no se ofrece la acción
    @Test
    fun `given no pack for sale when the store opens then select all is not offered`() = runTest {
        givenPacks(listOf(p1, p2))
        entitlements.setEntitlements(Entitlements(unlocked = setOf(p1), pending = setOf(p2)))

        val viewModel = viewModel()

        viewModel.loaded.canSelectAll.shouldBeFalse()
    }

    // Scenario: Total de dos paquetes
    @Test
    fun `given two packs for sale when selecting both then the total adds their prices`() = runTest {
        givenPacks(listOf(p1, p2))
        val viewModel = viewModel()

        viewModel.select(listOf(p1, p2))

        viewModel.loaded.total shouldBe Price(amountMicros = 1_980_000, currencyCode = "EUR")
        viewModel.loaded.canPurchase.shouldBeTrue()
    }

    // Scenario: Sin selección el botón está deshabilitado
    @Test
    fun `given no selection when the store opens then the total is zero and purchase is disabled`() = runTest {
        givenPacks(listOf(p1))

        val viewModel = viewModel()

        viewModel.loaded.total shouldBe Price(amountMicros = 0, currencyCode = "EUR")
        viewModel.loaded.canPurchase.shouldBeFalse()
    }

    private fun givenSelected(ids: List<PackId>, result: PurchaseResult): StoreViewModel {
        givenPacks(ids)
        purchases.purchaseResult = { result }
        return viewModel().apply { select(ids) }
    }

    private fun StoreViewModel.purchase() = onAction(StoreAction.Purchase)

    // Scenario: Comprar dos paquetes en una compra
    @Test
    fun `given two selected packs when purchasing then a single purchase includes both`() = runTest {
        val viewModel = givenSelected(listOf(p1, p2), PurchaseResult.Cancelled)

        viewModel.purchase()

        purchases.purchasedSets shouldContainExactly listOf(setOf(p1, p2))
    }

    // Scenario: Compra en curso
    @Test
    fun `given a purchase in progress when tapping again then purchase is disabled and only one is made`() = runTest {
        givenPacks(listOf(p1))
        val result = CompletableDeferred<PurchaseResult>()
        var calls = 0
        val slowPurchases = object : PurchaseRepository by purchases {
            override suspend fun purchase(packIds: Set<PackId>): PurchaseResult {
                calls++
                return result.await()
            }
        }
        val viewModel = viewModel(slowPurchases)
        viewModel.select(listOf(p1))

        viewModel.purchase()
        viewModel.purchase()

        viewModel.loaded.isPurchasing.shouldBeTrue()
        viewModel.loaded.canPurchase.shouldBeFalse()
        calls shouldBe 1

        result.complete(PurchaseResult.Cancelled)

        viewModel.loaded.isPurchasing.shouldBeFalse()
        viewModel.loaded.canPurchase.shouldBeTrue()
    }

    // Scenario: Compra completada
    @Test
    fun `given two selected packs when the purchase completes then they are unlocked and deselected`() = runTest {
        val viewModel = givenSelected(listOf(p1, p2), PurchaseResult.Cancelled)
        purchases.purchaseResult = { ids ->
            entitlements.setEntitlements(Entitlements(unlocked = ids, pending = emptySet()))
            PurchaseResult.Completed(ids)
        }

        viewModel.purchase()

        viewModel.loaded.message shouldBe StoreMessage.Unlocked
        viewModel.loaded.selection.shouldBeEmpty()
        viewModel.statusOf(p1) shouldBe StorePackStatus.Owned
        viewModel.statusOf(p2) shouldBe StorePackStatus.Owned
    }

    // Scenario: Compra pendiente
    @Test
    fun `given a selected pack when the purchase stays pending then it is pending and deselected`() = runTest {
        val viewModel = givenSelected(listOf(p1), PurchaseResult.Cancelled)
        purchases.purchaseResult = { ids ->
            entitlements.setEntitlements(Entitlements(unlocked = emptySet(), pending = ids))
            PurchaseResult.Pending(ids)
        }

        viewModel.purchase()

        viewModel.loaded.message shouldBe StoreMessage.Pending
        viewModel.loaded.selection.shouldBeEmpty()
        viewModel.statusOf(p1) shouldBe StorePackStatus.Pending
    }

    // Scenario: Compra cancelada
    @Test
    fun `given a selected pack when the purchase is cancelled then nothing changes`() = runTest {
        val viewModel = givenSelected(listOf(p1), PurchaseResult.Cancelled)

        viewModel.purchase()

        purchases.purchasedSets shouldHaveSize 1
        viewModel.loaded.message.shouldBeNull()
        viewModel.loaded.selection shouldBe setOf(p1)
        viewModel.statusOf(p1) shouldBe StorePackStatus.ForSale(price)
    }

    // Scenario: Compra de un paquete ya poseído
    @Test
    fun `given an already owned result when purchasing then it is reported and entitlements reconciled`() = runTest {
        val viewModel = givenSelected(listOf(p1), PurchaseResult.AlreadyOwned)

        viewModel.purchase()

        viewModel.loaded.message shouldBe StoreMessage.AlreadyOwned
        entitlements.refreshCount shouldBe 1
    }

    // Scenario: Compra fallida
    @Test
    fun `given a selected pack when the purchase fails then an error is shown and the selection kept`() = runTest {
        val viewModel = givenSelected(listOf(p1), PurchaseResult.Error)

        viewModel.purchase()

        viewModel.loaded.message shouldBe StoreMessage.Error
        viewModel.loaded.selection shouldBe setOf(p1)
        viewModel.statusOf(p1) shouldBe StorePackStatus.ForSale(price)
    }

    // Scenario: El mensaje se muestra una sola vez
    @Test
    fun `given a shown message when it is dismissed then no message remains`() = runTest {
        val viewModel = givenSelected(listOf(p1), PurchaseResult.Completed(setOf(p1)))
        viewModel.purchase()
        viewModel.loaded.message shouldBe StoreMessage.Unlocked

        viewModel.onAction(StoreAction.MessageShown)

        viewModel.loaded.message.shouldBeNull()
    }

    // Scenario: Compra sin compras disponibles
    @Test
    fun `given purchases unavailable when purchasing then nothing is for sale from then on`() = runTest {
        val viewModel = givenSelected(listOf(p1, p2), PurchaseResult.PurchasesUnavailable)

        viewModel.purchase()
        // Later entitlement changes and actions must not bring the sale back.
        entitlements.setEntitlements(unlocked(p2))
        viewModel.select(listOf(p1))
        viewModel.onAction(StoreAction.SelectAllLocked)

        viewModel.loaded.purchasesAvailable.shouldBeFalse()
        viewModel.statusOf(p1) shouldBe StorePackStatus.NotForSale
        viewModel.statusOf(p2) shouldBe StorePackStatus.Owned
        viewModel.loaded.selection.shouldBeEmpty()
        viewModel.loaded.total.shouldBeNull()
        viewModel.loaded.canSelectAll.shouldBeFalse()
        viewModel.loaded.canPurchase.shouldBeFalse()
        viewModel.loaded.message.shouldBeNull()
    }

    // Scenario: Oferta sin compras disponibles
    @Test
    fun `given offers unavailable when the store opens then packs are listed without sale controls`() = runTest {
        givenPacks(listOf(p1, p2))
        purchases.offersResult = OffersResult.PurchasesUnavailable
        entitlements.setEntitlements(unlocked(p2))

        val viewModel = viewModel()

        viewModel.loaded.purchasesAvailable.shouldBeFalse()
        viewModel.statusOf(p1) shouldBe StorePackStatus.NotForSale
        viewModel.statusOf(p2) shouldBe StorePackStatus.Owned
        viewModel.loaded.total.shouldBeNull()
        viewModel.loaded.canSelectAll.shouldBeFalse()
        viewModel.loaded.canPurchase.shouldBeFalse()
    }
}
