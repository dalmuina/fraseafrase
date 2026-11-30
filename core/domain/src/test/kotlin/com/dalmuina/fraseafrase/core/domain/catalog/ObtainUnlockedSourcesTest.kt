package com.dalmuina.fraseafrase.core.domain.catalog

import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObtainUnlockedSourcesTest {

    // Scenario: Sin derechos solo está desbloqueada la base (spec: phrase-sources)
    @Test
    fun `given no entitlements when obtaining unlocked sources then only the base is unlocked`() = runTest {
        // Given
        val useCase = ObtainUnlockedSources(FakeEntitlementRepository(Entitlements.NONE))

        // When
        val sources = useCase()

        // Then
        sources shouldContainExactlyInAnyOrder listOf(PhraseSource.Base)
    }

    // Scenario: Un paquete desbloqueado se suma a la base (spec: phrase-sources)
    @Test
    fun `given an unlocked pack and a pending one when obtaining unlocked sources then only the unlocked is added`() =
        runTest {
            // Given
            val entitlements = Entitlements(unlocked = setOf(PackId("p1")), pending = setOf(PackId("p2")))
            val useCase = ObtainUnlockedSources(FakeEntitlementRepository(entitlements))

            // When
            val sources = useCase()

            // Then
            sources shouldContainExactlyInAnyOrder listOf(PhraseSource.Base, PhraseSource.Pack(PackId("p1")))
        }
}
