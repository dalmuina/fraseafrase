package com.dalmuina.fraseafrase.core.domain.welcome

import kotlinx.coroutines.flow.Flow

/** State of the initial welcome: whether the user has already completed it. */
interface WelcomeRepository {
    val completed: Flow<Boolean>

    suspend fun markCompleted()
}
