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

// Spec: phrase-sources, "Fuentes efectivas para la tanda"
class ObtainEffectiveSourcesTest {

    private val packId = PackId("p1")
    private val pack = PhraseSource.Pack(packId)
    private val unlockedP1 = Entitlements(unlocked = setOf(packId), pending = emptySet())

    private fun useCase(
        entitlements: FakeEntitlementRepository,
        excluded: Set<PhraseSource> = emptySet(),
    ) = ObtainEffectiveSources(
        obtainUnlockedSources = ObtainUnlockedSources(entitlements),
        sourceFilterRepository = FakeSourceFilterRepository(excluded),
    )

    // Scenario: Sin exclusiones son todas las desbloqueadas
    @Test
    fun `given the base and a pack unlocked and no exclusions then both are effective`() = runTest {
        // Given
        val useCase = useCase(FakeEntitlementRepository(unlockedP1))

        // When
        val effective = useCase()

        // Then
        effective shouldBe setOf(PhraseSource.Base, pack)
    }

    // Scenario: Una fuente excluida queda fuera
    @Test
    fun `given the base excluded when obtaining the effective sources then only the pack remains`() = runTest {
        // Given
        val useCase = useCase(FakeEntitlementRepository(unlockedP1), excluded = setOf(PhraseSource.Base))

        // When
        val effective = useCase()

        // Then
        effective shouldBe setOf<PhraseSource>(pack)
    }

    // Scenario: Excluirlas todas equivale a no excluir ninguna
    @Test
    fun `given every unlocked source excluded then all of them are effective`() = runTest {
        // Given
        val useCase = useCase(FakeEntitlementRepository(unlockedP1), excluded = setOf(PhraseSource.Base, pack))

        // When
        val effective = useCase()

        // Then
        effective shouldBe setOf(PhraseSource.Base, pack)
    }

    // Scenario: Un paquete excluido sin derecho se ignora
    @Test
    fun `given an excluded pack without entitlement then only the base is effective`() = runTest {
        // Given
        val useCase = useCase(FakeEntitlementRepository(), excluded = setOf(pack))

        // When
        val effective = useCase()

        // Then
        effective shouldBe setOf<PhraseSource>(PhraseSource.Base)
    }

    // Scenario: Un paquete recién desbloqueado entra activo
    @Test
    fun `given a pack unlocked afterwards when obtaining the effective sources again then it is included`() =
        runTest {
            // Given
            val entitlements = FakeEntitlementRepository()
            val useCase = useCase(entitlements)
            useCase() shouldBe setOf<PhraseSource>(PhraseSource.Base)

            // When
            entitlements.setEntitlements(unlockedP1)
            val effective = useCase()

            // Then
            effective shouldBe setOf(PhraseSource.Base, pack)
        }
}
