package com.dalmuina.fraseafrase

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class RefreshEntitlementsOnStartTest {

    // lifecycleScope runs on Dispatchers.Main.
    @JvmField
    @RegisterExtension
    val mainDispatcherExtension = MainDispatcherExtension()

    private val repository = FakeEntitlementRepository()

    private fun createdOwnerWithObserver(): TestLifecycleOwner {
        val owner = TestLifecycleOwner(Lifecycle.State.CREATED, mainDispatcherExtension.testDispatcher)
        owner.lifecycle.addObserver(RefreshEntitlementsOnStart(repository))
        return owner
    }

    // Scenario: "Arranque" (pack-purchases)
    @Test
    fun `given a newly created screen when it comes to the foreground then it reconciles once`() {
        val owner = createdOwnerWithObserver()

        owner.handleLifecycleEvent(Lifecycle.Event.ON_START)

        repository.refreshCount shouldBe 1
    }

    // Scenario: "Vuelta desde segundo plano" (pack-purchases)
    @Test
    fun `given a reconciled screen when it leaves and returns to the foreground then it has reconciled twice`() {
        val owner = createdOwnerWithObserver()
        owner.handleLifecycleEvent(Lifecycle.Event.ON_START)

        owner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        owner.handleLifecycleEvent(Lifecycle.Event.ON_START)

        repository.refreshCount shouldBe 2
    }
}
