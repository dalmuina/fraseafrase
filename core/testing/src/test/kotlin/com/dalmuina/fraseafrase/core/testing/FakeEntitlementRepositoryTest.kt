package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class FakeEntitlementRepositoryTest {

    // Design D6: the fake emits the configured initial state.
    @Test
    fun `given a fake with initial entitlements when reading then it emits the initial state`() = runTest {
        // Given
        val initial = Entitlements(unlocked = setOf(PackId("0001")), pending = emptySet())
        val fake = FakeEntitlementRepository(initial)

        // When
        val emitted = fake.entitlements.first()

        // Then
        emitted shouldBe initial
    }

    // Design D6: setEntitlements replaces the emitted state.
    @Test
    fun `given a fake when setting entitlements then it emits the new state`() = runTest {
        // Given
        val fake = FakeEntitlementRepository()
        val newState = Entitlements(unlocked = emptySet(), pending = setOf(PackId("0002")))

        // When
        fake.setEntitlements(newState)

        // Then
        fake.entitlements.first() shouldBe newState
    }

    // Design D6: refresh is counted so that tests can assert how many reconciliations happened.
    @Test
    fun `given a fake when refreshing twice then the refresh count is two`() = runTest {
        // Given
        val fake = FakeEntitlementRepository()

        // When
        fake.refresh()
        fake.refresh()

        // Then
        fake.refreshCount shouldBe 2
    }
}
