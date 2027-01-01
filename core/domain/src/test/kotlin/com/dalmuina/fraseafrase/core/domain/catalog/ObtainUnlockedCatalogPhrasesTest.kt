package com.dalmuina.fraseafrase.core.domain.catalog

import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import com.dalmuina.fraseafrase.core.testing.anObtainCatalogPhrases
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObtainUnlockedCatalogPhrasesTest {

    private val targetLocale = LanguageTag("pt-PT")
    private val baseId = "0000-a1-saludos-001"
    private val packedId = "1000-a1-saludos-001"
    private val unlocked = Entitlements(unlocked = setOf(PackId("p1")), pending = emptySet())

    private val catalog = CatalogLoadResult.Loaded(
        listOf(
            aCatalogPhrase(id = baseId),
            aCatalogPhrase(id = packedId, catalogSource = PhraseSource.Pack(PackId("p1"))),
        ),
    )

    private fun useCase(
        entitlements: FakeEntitlementRepository,
        loaded: CatalogLoadResult = catalog,
    ) = ObtainUnlockedCatalogPhrases(
        obtainCatalogPhrases = anObtainCatalogPhrases(FakeCatalogRepository(loaded)),
        obtainUnlockedSources = ObtainUnlockedSources(entitlements),
    )

    private fun CatalogLoadResult.ids() = shouldBeInstanceOf<CatalogLoadResult.Loaded>().phrases.map { it.id }

    // Scenario: Las frases de un paquete bloqueado no están disponibles (spec: phrase-sources)
    @Test
    fun `given a locked pack when obtaining the available phrases then only the base ones are returned`() = runTest {
        // Given
        val useCase = useCase(FakeEntitlementRepository(Entitlements.NONE))

        // When
        val result = useCase(targetLocale)

        // Then
        result.ids() shouldContainExactly listOf(PhraseId(baseId))
    }

    // Scenario: Las frases de un paquete desbloqueado están disponibles después de la base (spec: phrase-sources)
    @Test
    fun `given an unlocked pack when obtaining the available phrases then they follow the base ones`() = runTest {
        // Given
        val useCase = useCase(FakeEntitlementRepository(unlocked))

        // When
        val result = useCase(targetLocale)

        // Then
        result.ids() shouldContainExactly listOf(PhraseId(baseId), PhraseId(packedId))
    }

    // Scenario: Perder y recuperar el derecho no lanza ningún error (spec: phrase-sources)
    @Test
    fun `given an unlocked pack when its entitlement is lost and recovered then its phrases leave and return`() =
        runTest {
            // Given
            val entitlements = FakeEntitlementRepository(unlocked)
            val useCase = useCase(entitlements)

            // When
            entitlements.setEntitlements(Entitlements.NONE)
            val lost = useCase(targetLocale)
            entitlements.setEntitlements(unlocked)
            val recovered = useCase(targetLocale)

            // Then
            lost.ids() shouldContainExactly listOf(PhraseId(baseId))
            recovered.ids() shouldContainExactly listOf(PhraseId(baseId), PhraseId(packedId))
        }

    // A catalog failure is not filtered (spec: phrase-sources, design D2)
    @Test
    fun `given an unreadable catalog when obtaining the available phrases then the failure passes unchanged`() =
        runTest {
            // Given
            val failed = CatalogLoadResult.Failed(CatalogLoadError.AssetUnreadable)
            val useCase = useCase(FakeEntitlementRepository(), failed)

            // When
            val result = useCase(targetLocale)

            // Then
            result shouldBe failed
        }
}
