package com.dalmuina.fraseafrase.core.domain.purchases

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class EntitlementsTest {

    // Scenario: Un paquete no está desbloqueado y pendiente a la vez (spec pack-purchases)
    @Test
    fun `given a pack both unlocked and pending when building entitlements then throws IllegalArgumentException`() {
        // Given
        val pack = PackId("1000-pt-viajes")

        // When / Then
        shouldThrow<IllegalArgumentException> {
            Entitlements(unlocked = setOf(pack), pending = setOf(pack))
        }
    }

    // Scenario: Sin datos de compras solo está desbloqueada la base (spec pack-purchases)
    @Test
    fun `given no purchase data when reading none then no pack is unlocked or pending`() {
        // When
        val none = Entitlements.NONE

        // Then
        none.unlocked.shouldBeEmpty()
        none.pending.shouldBeEmpty()
    }

    // Scenario: Un paquete no está desbloqueado y pendiente a la vez, valid case (spec pack-purchases)
    @Test
    fun `given disjoint unlocked and pending sets when building entitlements then it is accepted`() {
        // Given
        val unlocked = PackId("1000-pt-viajes")
        val pending = PackId("1000-pt-trabajo")

        // When
        val entitlements = Entitlements(unlocked = setOf(unlocked), pending = setOf(pending))

        // Then
        entitlements.unlocked shouldBe setOf(unlocked)
        entitlements.pending shouldBe setOf(pending)
    }
}
