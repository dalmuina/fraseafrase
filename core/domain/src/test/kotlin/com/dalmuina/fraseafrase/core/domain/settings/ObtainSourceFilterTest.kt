package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import com.dalmuina.fraseafrase.core.testing.FakeSourceFilterRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

// Spec: phrase-sources, "Opciones del filtro de fuentes"
class ObtainSourceFilterTest {

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")
    private val registry = listOf(Pack(p1, "Pack one"), Pack(p2, "Pack two"))

    private fun useCase(
        entitlements: Entitlements,
        excluded: Set<PhraseSource> = emptySet(),
    ): ObtainSourceFilter {
        val obtainUnlockedSources = ObtainUnlockedSources(FakeEntitlementRepository(entitlements))
        return ObtainSourceFilter(
            packRepository = FakePackRepository(registry),
            obtainUnlockedSources = obtainUnlockedSources,
            obtainEffectiveSources = ObtainEffectiveSources(
                obtainUnlockedSources = obtainUnlockedSources,
                sourceFilterRepository = FakeSourceFilterRepository(excluded),
            ),
        )
    }

    // Scenario: Opciones con un paquete desbloqueado
    @Test
    fun `given an unlocked and a pending pack then the options are the base and the unlocked pack`() = runTest {
        // Given
        val useCase = useCase(Entitlements(unlocked = setOf(p1), pending = setOf(p2)))

        // When
        val options = useCase()

        // Then
        options shouldBe listOf(
            SourceFilterOption(PhraseSource.Base, packName = null, isActive = true, canDeactivate = true),
            SourceFilterOption(PhraseSource.Pack(p1), packName = "Pack one", isActive = true, canDeactivate = true),
        )
    }

    // Scenario: La única fuente efectiva no se puede desactivar
    @Test
    fun `given the base excluded then the only effective source cannot be deactivated`() = runTest {
        // Given
        val useCase = useCase(
            Entitlements(unlocked = setOf(p1), pending = emptySet()),
            excluded = setOf(PhraseSource.Base),
        )

        // When
        val options = useCase()

        // Then
        options shouldBe listOf(
            SourceFilterOption(PhraseSource.Base, packName = null, isActive = false, canDeactivate = true),
            SourceFilterOption(PhraseSource.Pack(p1), packName = "Pack one", isActive = true, canDeactivate = false),
        )
    }

    // Scenario: Sin paquetes desbloqueados solo está la base
    @Test
    fun `given no unlocked pack then the only option is the base`() = runTest {
        // Given
        val useCase = useCase(Entitlements.NONE)

        // When
        val options = useCase()

        // Then
        options.map { it.source } shouldBe listOf(PhraseSource.Base)
    }
}
