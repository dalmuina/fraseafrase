package com.dalmuina.fraseafrase

import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Welcome state for the tests that open [MainActivity], so they do not depend on what the device has saved
 * (add-welcome-tutorial design D6).
 */
class InMemoryWelcomeRepository(completed: Boolean = false) : WelcomeRepository {
    private val state = MutableStateFlow(completed)

    override val completed: Flow<Boolean> = state

    override suspend fun markCompleted() {
        state.value = true
    }
}
