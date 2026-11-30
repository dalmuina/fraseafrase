package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Fake of [EntitlementRepository] backed by a [MutableStateFlow].
 * [setEntitlements] replaces the emitted state; [refreshCount] counts the calls to [refresh].
 */
class FakeEntitlementRepository(
    initial: Entitlements = Entitlements.NONE,
) : EntitlementRepository {

    private val state = MutableStateFlow(initial)

    /** Number of calls received by [refresh]. */
    var refreshCount: Int = 0
        private set

    override val entitlements: StateFlow<Entitlements> = state

    override suspend fun refresh() {
        refreshCount++
    }

    /** Replaces the emitted entitlements. */
    fun setEntitlements(entitlements: Entitlements) {
        state.value = entitlements
    }
}
