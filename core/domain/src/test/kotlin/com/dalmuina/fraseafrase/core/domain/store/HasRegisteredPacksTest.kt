package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class HasRegisteredPacksTest {

    // Scenario: Registro vacío (settings-screen)
    @Test
    fun `given an empty registry when asking for registered packs then there are none`() = runTest {
        // Given
        val hasRegisteredPacks = HasRegisteredPacks(FakePackRepository())

        // When
        val result = hasRegisteredPacks()

        // Then
        result.shouldBeFalse()
    }

    // Scenario: Registro con paquetes (settings-screen)
    @Test
    fun `given a registry with a pack when asking for registered packs then there are some`() = runTest {
        // Given
        val hasRegisteredPacks = HasRegisteredPacks(FakePackRepository(listOf(Pack(PackId("p1"), "Viajes"))))

        // When
        val result = hasRegisteredPacks()

        // Then
        result.shouldBeTrue()
    }
}
