package com.dalmuina.fraseafrase.ui

import app.cash.turbine.test
import com.dalmuina.fraseafrase.core.domain.welcome.ObserveWelcomeCompleted
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import com.dalmuina.fraseafrase.core.testing.FakeWelcomeRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class StartViewModelTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension()

    // Scenario: Primer arranque (spec: welcome): nothing is shown until the welcome state is read.
    @Test
    fun `given the welcome state is not read yet when starting then it is loading`() = runTest {
        val silentRepository = object : WelcomeRepository {
            override val completed: Flow<Boolean> = MutableSharedFlow()

            override suspend fun markCompleted() = Unit
        }

        StartViewModel(ObserveWelcomeCompleted(silentRepository)).uiState.test {
            awaitItem() shouldBe StartUiState.Loading
            expectNoEvents()
        }
    }

    // Scenario: Primer arranque (spec: welcome)
    @Test
    fun `given the welcome is not completed when starting then the welcome is shown`() = runTest {
        val viewModel = StartViewModel(ObserveWelcomeCompleted(FakeWelcomeRepository(completed = false)))

        viewModel.uiState.test {
            expectMostRecentItem() shouldBe StartUiState.Welcome
        }
    }

    // Scenario: Arranque muestra la práctica seleccionada (spec: app-navigation)
    @Test
    fun `given the welcome is shown when it gets completed then the main screens are shown`() = runTest {
        val repository = FakeWelcomeRepository(completed = false)
        val viewModel = StartViewModel(ObserveWelcomeCompleted(repository))

        viewModel.uiState.test {
            expectMostRecentItem() shouldBe StartUiState.Welcome

            repository.markCompleted()

            awaitItem() shouldBe StartUiState.Main
        }
    }
}
