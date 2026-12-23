package com.dalmuina.fraseafrase.feature.session

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadError
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.practice.PracticeChange
import com.dalmuina.fraseafrase.core.domain.practice.PracticeSnapshot
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.SelfAssessment
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** Coming back to the practice screen after a revert (spec: practice-session). */
@OptIn(ExperimentalCoroutinesApi::class)
class PracticeSessionResumeTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension(StandardTestDispatcher())

    private val entitlements = FakeEntitlementRepository()

    private val unreadableCatalog = CatalogLoadResult.Failed(CatalogLoadError.AssetUnreadable)

    // Scenario: Revertir, salir y volver conserva la frase revelada y la posición (spec: practice-session)
    @Test
    fun `given a reverted answer when coming back then the phrase stays revealed in its position`() = runTest {
        // Given: A and B answered, and the answer of B reverted
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B", "C")))
        val viewModel = loadedViewModel(practice, SwitchableCatalogRepository(catalogOf("A", "B", "C")))
        answerShown(viewModel)
        answerShown(viewModel)
        revert(viewModel)
        val reverted = viewModel.practicing()

        // When
        resume(viewModel)

        // Then
        viewModel.practicing() shouldBe reverted
        reverted.current.id.value shouldBe "B"
        reverted.revealed shouldBe true
        reverted.index shouldBe 2
        reverted.total shouldBe 3
    }

    // Scenario: Cambian los derechos entre autoevaluar y revertir (spec: practice-session)
    @Test
    fun `given a batch recomposed on revert when answering then that answer can be reverted`() = runTest {
        // Given: a pack is unlocked between answering and reverting
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val viewModel = loadedViewModel(practice, SwitchableCatalogRepository(catalogWithPack))
        answerShown(viewModel)
        unlockPack()
        revert(viewModel)

        // When: answering without a level change
        viewModel.onAction(PracticeSessionAction.HideTranslation)
        val shown = viewModel.practicing().current.id
        answerShown(viewModel)

        // Then
        val next = viewModel.practicing()
        next.current.id shouldNotBe shown
        next.canRevertLastAnswer shouldBe true
    }

    // Scenario: La misma tanda vuelve a estar disponible tras el estado vacío (spec: practice-session)
    @Test
    fun `given the empty state when the same batch is back then it is shown again`() = runTest {
        // Given: batch A, B was shown, then there was nothing to practise
        val snapshot = activeBatchSnapshot(order = listOf("A", "B"))
        val practice = FakePracticeRepository(snapshot)
        val catalog = SwitchableCatalogRepository(catalogOf("A", "B"))
        val viewModel = loadedViewModel(practice, catalog)
        catalog.result = loaded()
        replaceSnapshot(practice, snapshot.copy(activeBatch = null))
        resume(viewModel)
        viewModel.uiState.value shouldBe PracticeSessionUiState.NothingToPractice
        catalog.result = catalogOf("A", "B")
        replaceSnapshot(practice, snapshot)

        // When
        resume(viewModel)

        // Then
        assertFirstPhraseShown(viewModel)
    }

    // Scenario: El catálogo vuelve a leerse tras un error (spec: practice-session)
    @Test
    fun `given the catalog error when the catalog is readable again then the batch is shown again`() = runTest {
        // Given: batch A, B was shown, then the catalog failed
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val catalog = SwitchableCatalogRepository(catalogOf("A", "B"))
        val viewModel = loadedViewModel(practice, catalog)
        catalog.result = unreadableCatalog
        resume(viewModel)
        viewModel.uiState.value shouldBe PracticeSessionUiState.CatalogError
        catalog.result = catalogOf("A", "B")

        // When
        resume(viewModel)

        // Then
        assertFirstPhraseShown(viewModel)
    }

    // Scenario: El catálogo deja de leerse al revertir (spec: practice-session)
    @Test
    fun `given an unreadable catalog when reverting then the catalog error is shown`() = runTest {
        // Given: an answer that can be reverted, and a catalog that stops being readable
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val catalog = SwitchableCatalogRepository(catalogOf("A", "B"))
        val viewModel = loadedViewModel(practice, catalog)
        answerShown(viewModel)
        viewModel.practicing().canRevertLastAnswer shouldBe true
        catalog.result = unreadableCatalog

        // When
        revert(viewModel)

        // Then
        viewModel.uiState.value shouldBe PracticeSessionUiState.CatalogError
    }

    // Scenario: No quedan frases disponibles al revertir (spec: practice-session)
    @Test
    fun `given no phrases left when reverting then there is nothing to practise`() = runTest {
        // Given: an answer that can be reverted, new entitlements and a catalog without phrases
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val catalog = SwitchableCatalogRepository(catalogOf("A", "B"))
        val viewModel = loadedViewModel(practice, catalog)
        answerShown(viewModel)
        viewModel.practicing().canRevertLastAnswer shouldBe true
        unlockPack()
        catalog.result = loaded()

        // When
        revert(viewModel)

        // Then
        viewModel.uiState.value shouldBe PracticeSessionUiState.NothingToPractice
    }

    private fun assertFirstPhraseShown(viewModel: PracticeSessionViewModel) {
        val shown = viewModel.practicing()
        shown.current.id.value shouldBe "A"
        shown.revealed shouldBe false
        shown.index shouldBe 1
        shown.total shouldBe 2
    }

    private suspend fun replaceSnapshot(practice: FakePracticeRepository, snapshot: PracticeSnapshot) {
        practice.transact(FakeSettingsRepository.DEFAULT_LOCALE) { PracticeChange(snapshot, Unit) }
    }

    private fun TestScope.loadedViewModel(
        practice: FakePracticeRepository,
        catalog: SwitchableCatalogRepository,
    ): PracticeSessionViewModel {
        val viewModel = sessionViewModelWith(
            practice = practice,
            catalogRepository = catalog,
            environment = SessionEnvironment(entitlementRepository = entitlements),
        )
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.answerShown(viewModel: PracticeSessionViewModel) {
        viewModel.onAction(PracticeSessionAction.Reveal)
        viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
        advanceUntilIdle()
    }

    private fun TestScope.revert(viewModel: PracticeSessionViewModel) {
        viewModel.onAction(PracticeSessionAction.RevertLastAnswer)
        advanceUntilIdle()
    }

    private fun TestScope.resume(viewModel: PracticeSessionViewModel) {
        viewModel.onAction(PracticeSessionAction.Resume)
        advanceUntilIdle()
    }

    private fun unlockPack() {
        entitlements.setEntitlements(Entitlements(unlocked = setOf(PackId("travel")), pending = emptySet()))
    }
}
