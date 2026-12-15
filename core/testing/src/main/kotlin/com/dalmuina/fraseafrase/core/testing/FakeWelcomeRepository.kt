package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Fake de [WelcomeRepository] en memoria. */
class FakeWelcomeRepository(completed: Boolean = false) : WelcomeRepository {

    private val state = MutableStateFlow(completed)

    override val completed: Flow<Boolean> = state

    override suspend fun markCompleted() {
        state.value = true
    }
}
