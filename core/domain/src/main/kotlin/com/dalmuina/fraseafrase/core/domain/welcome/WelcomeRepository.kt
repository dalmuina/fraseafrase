package com.dalmuina.fraseafrase.core.domain.welcome

import kotlinx.coroutines.flow.Flow

/** Estado de la bienvenida inicial: si el usuario ya la completó. */
interface WelcomeRepository {
    val completed: Flow<Boolean>

    suspend fun markCompleted()
}
