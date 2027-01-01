package com.dalmuina.fraseafrase.core.domain.store

import app.cash.turbine.test
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadError
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogPhrase
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogRepository
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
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
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import com.dalmuina.fraseafrase.core.testing.FakePurchaseRepository
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObtainStoreCatalogTest {

    private val ptPt = LanguageTag("pt-PT")
    private val esEs = LanguageTag("es-ES")

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val p3 = PackId("p3")
    private val p4 = PackId("p4")

    private val price = Price(amountMicros = 990_000, currencyCode = "EUR")

    private val packs = FakePackRepository(
        listOf(
            Pack(p1, "Viajes", "Aeropuertos y hoteles"),
            Pack(p2, "Trabajo", "Reuniones y correos"),
            Pack(p3, "Comida"),
            Pack(p4, "Salud"),
        ),
    )
    private val purchases = FakePurchaseRepository().apply {
        offersResult = OffersResult.Available(listOf(p1, p2, p3).map { PackOffer(it, price) })
    }
    private val entitlements = FakeEntitlementRepository(
        Entitlements(unlocked = setOf(p1), pending = setOf(p2)),
    )

    private val requestedOffers = mutableListOf<Set<PackId>>()
    private val recordingPurchases = object : PurchaseRepository by purchases {
        override suspend fun offers(packIds: Set<PackId>): OffersResult {
            requestedOffers += packIds
            return purchases.offers(packIds)
        }
    }

    private fun useCase(
        catalog: CatalogRepository = FakeCatalogRepository(CatalogLoadResult.Loaded(emptyList()), ptPt),
    ): ObtainStoreCatalog {
        val sourceLanguage = ObtainSourceLanguage(FakeDeviceLocaleProvider(esEs), catalog, DefaultSourceLocale(esEs))
        return ObtainStoreCatalog(
            packRepository = packs,
            purchaseRepository = recordingPurchases,
            entitlementRepository = entitlements,
            obtainActiveLanguage = ObtainActiveLanguage(FakeSettingsRepository(), sourceLanguage, catalog),
            obtainCatalogPhrases = ObtainCatalogPhrasesForActiveLanguage(sourceLanguage, catalog),
        )
    }

    private suspend fun ObtainStoreCatalog.current(): StoreCatalog = invoke().first()

    private fun StoreCatalog.statusOf(id: PackId): StorePackStatus = packs.single { it.id == id }.status

    // Scenario: Dos paquetes en orden del registro
    @Test
    fun `given registered packs when obtaining the store then they keep registry order with name and description`() =
        runTest {
            // When
            val catalog = useCase().current()

            // Then
            catalog.packs.map { Triple(it.id, it.name, it.description) }.shouldContainExactly(
                Triple(p1, "Viajes", "Aeropuertos y hoteles"),
                Triple(p2, "Trabajo", "Reuniones y correos"),
                Triple(p3, "Comida", ""),
                Triple(p4, "Salud", ""),
            )
            requestedOffers shouldBe listOf(setOf(p1, p2, p3, p4))
        }

    // Scenario: Paquete comprado
    @Test
    fun `given an unlocked pack when obtaining the store then it is owned`() = runTest {
        // When
        val catalog = useCase().current()

        // Then
        catalog.statusOf(p1) shouldBe StorePackStatus.Owned
        catalog.purchasesAvailable.shouldBeTrue()
    }

    // Scenario: Paquete pendiente
    @Test
    fun `given a pending pack when obtaining the store then it is pending`() = runTest {
        // When
        val catalog = useCase().current()

        // Then
        catalog.statusOf(p2) shouldBe StorePackStatus.Pending
    }

    // Scenario: Paquete sin oferta
    @Test
    fun `given locked packs when only one has an offer then the other is not for sale`() = runTest {
        // When
        val catalog = useCase().current()

        // Then
        catalog.statusOf(p3) shouldBe StorePackStatus.ForSale(price)
        catalog.statusOf(p4) shouldBe StorePackStatus.NotForSale
    }

    // Scenario: Oferta sin compras disponibles
    @Test
    fun `given purchases unavailable when obtaining the store then no pack is for sale`() = runTest {
        // Given
        purchases.offersResult = OffersResult.PurchasesUnavailable

        // When
        val catalog = useCase().current()

        // Then
        catalog.purchasesAvailable.shouldBeFalse()
        catalog.packs.map { it.status }.shouldContainExactly(
            StorePackStatus.Owned,
            StorePackStatus.Pending,
            StorePackStatus.NotForSale,
            StorePackStatus.NotForSale,
        )
    }

    // Design D3: offers are not queried with an empty registry
    @Test
    fun `given an empty registry when obtaining the store then offers are not queried`() = runTest {
        // Given
        packs.registeredPacks = emptyList()

        // When
        val catalog = useCase().current()

        // Then
        catalog.packs.shouldBeEmpty()
        requestedOffers.shouldBeEmpty()
    }

    // Scenario: Desplegar las muestras
    @Test
    fun `given a pack with samples when obtaining the store then they follow sample order with level and texts`() =
        runTest {
            // Given
            val ids = (1..10).map { "1000-a1-saludos-%03d".format(it) }
            packs.registeredPacks = listOf(Pack(p3, "Comida", sampleIds = ids.map(::PhraseId)))
            val targets = listOf(aCatalogPhrase(id = ids[0], target = "Bom dia")) +
                ids.drop(1).map { aCatalogPhrase(id = it, level = CefrLevel.A2, target = "pt $it") }
            val sources = listOf(aCatalogPhrase(id = ids[0], target = "Buenos días")) +
                ids.drop(1).map { aCatalogPhrase(id = it, target = "es $it") }

            // When
            val catalog = useCase(catalogOf(targets.reversed(), sources)).current()

            // Then
            val samples = catalog.packs.single().samples
            samples.first() shouldBe PackSample(CefrLevel.A1, "Bom dia", "Buenos días")
            samples.map { it.target } shouldBe listOf("Bom dia") + ids.drop(1).map { "pt $it" }
        }

    // Scenario: Muestra de un paquete en ruso (spec: pack-store)
    @Test
    fun `given a romanized sample when obtaining the store then it shows the romanization`() = runTest {
        // Given
        val id = "1000-a1-saludos-001"
        packs.registeredPacks = listOf(Pack(p1, "Viajes", sampleIds = listOf(PhraseId(id))))
        val target = aCatalogPhrase(id = id, target = "Доброе утро").copy(romanization = "Dobroye utro")
        val source = aCatalogPhrase(id = id, target = "Buenos días")

        // When
        val catalog = useCase(catalogOf(listOf(target), listOf(source))).current()

        // Then
        catalog.packs.single().samples.shouldContainExactly(PackSample(CefrLevel.A1, "Dobroye utro", "Buenos días"))
    }

    // Scenario: Muestra sin transliteración (spec: pack-store)
    @Test
    fun `given a sample without romanization when obtaining the store then it shows the target`() = runTest {
        // Given
        val id = "1000-a1-saludos-001"
        packs.registeredPacks = listOf(Pack(p1, "Viajes", sampleIds = listOf(PhraseId(id))))
        val target = aCatalogPhrase(id = id, target = "Bom dia")
        val source = aCatalogPhrase(id = id, target = "Buenos días")

        // When
        val catalog = useCase(catalogOf(listOf(target), listOf(source))).current()

        // Then
        catalog.packs.single().samples.shouldContainExactly(PackSample(CefrLevel.A1, "Bom dia", "Buenos días"))
    }

    // Scenario: Una muestra que no está en el catálogo se omite
    @Test
    fun `given a sample missing from the catalog when obtaining the store then it is omitted`() = runTest {
        // Given
        packs.registeredPacks = listOf(Pack(p3, "Comida", sampleIds = listOf(PhraseId("missing"), PhraseId("a"))))
        val phrases = listOf(aCatalogPhrase(id = "a", target = "Olá"))

        // When
        val catalog = useCase(FakeCatalogRepository(CatalogLoadResult.Loaded(phrases), ptPt)).current()

        // Then
        catalog.packs.single().samples.map { it.target } shouldBe listOf("Olá")
    }

    // Scenario: Un catálogo que no se carga deja los paquetes sin muestras
    @Test
    fun `given a catalog that fails to load when obtaining the store then packs have no samples`() = runTest {
        // Given
        packs.registeredPacks = listOf(Pack(p3, "Comida", "Platos", listOf(PhraseId("a"))))
        val failed = FakeCatalogRepository(CatalogLoadResult.Failed(CatalogLoadError.AssetUnreadable), ptPt)

        // When
        val pack = useCase(failed).current().packs.single()

        // Then
        pack.name shouldBe "Comida"
        pack.description shouldBe "Platos"
        pack.samples.shouldBeEmpty()
    }

    // Scenario: Reembolso con la tienda abierta
    @Test
    fun `given an owned pack when it loses the entitlement then it is emitted as for sale`() = runTest {
        useCase().invoke().test {
            // Given
            awaitItem().statusOf(p1) shouldBe StorePackStatus.Owned

            // When
            entitlements.setEntitlements(Entitlements(unlocked = emptySet(), pending = setOf(p2)))

            // Then
            awaitItem().statusOf(p1) shouldBe StorePackStatus.ForSale(price)
            requestedOffers.size shouldBe 1
        }
    }

    // Scenario: Una compra pendiente que se completa
    @Test
    fun `given a pending pack when its purchase completes then it is emitted as owned`() = runTest {
        useCase().invoke().test {
            // Given
            awaitItem().statusOf(p2) shouldBe StorePackStatus.Pending

            // When
            entitlements.setEntitlements(Entitlements(unlocked = setOf(p1, p2), pending = emptySet()))

            // Then
            awaitItem().statusOf(p2) shouldBe StorePackStatus.Owned
        }
    }

    private fun catalogOf(targets: List<CatalogPhrase>, sources: List<CatalogPhrase>): CatalogRepository =
        FakeCatalogRepository.withCatalogs(
            mapOf(ptPt to CatalogLoadResult.Loaded(targets), esEs to CatalogLoadResult.Loaded(sources)),
        )
}
