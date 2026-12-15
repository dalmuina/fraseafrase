package com.dalmuina.fraseafrase.core.domain.welcome

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveWelcomeCompleted @Inject constructor(private val welcomeRepository: WelcomeRepository) {

    operator fun invoke(): Flow<Boolean> = welcomeRepository.completed
}
