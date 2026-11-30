package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakeSourceFilterRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

// Spec: phrase-sources, "Activar y desactivar una fuente"
class SetSourceActiveTest {

    private val packId = PackId("p1")
    private val pack = PhraseSource.Pack(packId)
    private val obtainUnlockedSources = ObtainUnlockedSources(
        FakeEntitlementRepository(Entitlements(unlocked = setOf(packId), pending = emptySet())),
    )

    private fun effectiveSources(filter: FakeSourceFilterRepository) =
        ObtainEffectiveSources(obtainUnlockedSources, filter)

    private fun useCase(filter: FakeSourceFilterRepository) =
        SetSourceActive(filter, effectiveSources(filter))

    // Scenario: Desactivar una fuente la excluye
    @Test
    fun `given no exclusions when deactivating the base then it is excluded`() = runTest {
        // Given
        val filter = FakeSourceFilterRepository()

        // When
        val result = useCase(filter)(PhraseSource.Base, active = false)

        // Then
        result shouldBe SetSourceResult.Applied
        filter.excludedSources() shouldBe setOf<PhraseSource>(PhraseSource.Base)
        effectiveSources(filter)() shouldBe setOf<PhraseSource>(pack)
    }

    // Scenario: Activar una fuente la vuelve a incluir
    @Test
    fun `given the base excluded when activating it then nothing is excluded`() = runTest {
        // Given
        val filter = FakeSourceFilterRepository(setOf(PhraseSource.Base))

        // When
        val result = useCase(filter)(PhraseSource.Base, active = true)

        // Then
        result shouldBe SetSourceResult.Applied
        filter.excludedSources() shouldBe emptySet()
        effectiveSources(filter)() shouldBe setOf(PhraseSource.Base, pack)
    }

    // Scenario: Desactivar la única fuente efectiva se rechaza
    @Test
    fun `given a single effective source when deactivating it then it is rejected without changes`() = runTest {
        // Given
        val filter = FakeSourceFilterRepository(setOf(PhraseSource.Base))

        // When
        val result = useCase(filter)(pack, active = false)

        // Then
        result shouldBe SetSourceResult.RejectedLastActiveSource
        filter.excludedSources() shouldBe setOf<PhraseSource>(PhraseSource.Base)
    }

    // Scenario: Desactivar cuando estaban todas excluidas
    @Test
    fun `given every unlocked source excluded when deactivating the base then only the base is excluded`() = runTest {
        // Given: p2 has no entitlement, so only the base and p1 are unlocked
        val filter = FakeSourceFilterRepository(setOf(PhraseSource.Base, pack))

        // When
        val result = useCase(filter)(PhraseSource.Base, active = false)

        // Then
        result shouldBe SetSourceResult.Applied
        filter.excludedSources() shouldBe setOf<PhraseSource>(PhraseSource.Base)
        effectiveSources(filter)() shouldBe setOf<PhraseSource>(pack)
    }
}
