package com.dalmuina.fraseafrase.core.domain.welcome

import app.cash.turbine.test
import com.dalmuina.fraseafrase.core.testing.FakeWelcomeRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

// Bienvenida inicial (spec: welcome)
class ObserveWelcomeCompletedTest {

    // Scenario: Primer arranque
    @Test
    fun `given first launch when observing then it emits false and true after completing`() = runTest {
        // Given
        val repository = FakeWelcomeRepository()

        // When / Then
        ObserveWelcomeCompleted(repository)().test {
            awaitItem() shouldBe false
            repository.markCompleted()
            awaitItem() shouldBe true
        }
    }

    // Scenario: Arranque con la bienvenida completada
    @Test
    fun `given welcome already completed when observing then it emits true`() = runTest {
        // Given
        val repository = FakeWelcomeRepository(completed = true)

        // When / Then
        ObserveWelcomeCompleted(repository)().test {
            awaitItem() shouldBe true
        }
    }
}
