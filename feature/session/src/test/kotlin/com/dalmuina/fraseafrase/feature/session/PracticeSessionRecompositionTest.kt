package com.dalmuina.fraseafrase.feature.session

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.SelfAssessment
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * The active batch is recomposed while the practice screen is shown, so the last answer can no longer be reverted
 * (spec: practice-session, "No se ofrece revertir tras recomponer la tanda").
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PracticeSessionRecompositionTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension(StandardTestDispatcher())

    private val entitlements = FakeEntitlementRepository()

    private val catalogWithPack = loaded(
        aCatalogPhrase(id = "A"),
        aCatalogPhrase(id = "B"),
        aCatalogPhrase(id = "P", catalogSource = PhraseSource.Pack(PackId("travel"))),
    )

    // Scenario: Cambian los derechos y el usuario autoevalúa (spec: practice-session)
    @Test
    fun `given entitlements changed when answering then the recomposed batch cannot be reverted`() = runTest {
        // Given: batch A, B on screen with A revealed, and a pack unlocked afterwards
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val viewModel = loadedViewModel(practice)
        unlockPack()

        // When
        viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
        advanceUntilIdle()

        // Then: the recomposed batch is shown without revert, and reverting does nothing
        assertRevertUnavailable(viewModel, practice)
    }

    // Scenario: Cambian los derechos y el usuario autoevalúa (spec: practice-session), advance after a badge change
    @Test
    fun `given entitlements changed when consuming a badge change then the batch cannot be reverted`() = runTest {
        // Given: a hit on A certifies it, and a pack is unlocked before the transition ends
        val practice = FakePracticeRepository(levelUpOnHitSnapshot())
        val viewModel = loadedViewModel(practice)
        unlockPack()
        viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
        advanceUntilIdle()
        viewModel.practicing().badgeChange shouldNotBe null

        // When
        viewModel.onAction(PracticeSessionAction.ConsumeBadgeChange)
        advanceUntilIdle()

        // Then
        assertRevertUnavailable(viewModel, practice)
    }

    // Scenario: Cambian los derechos y el usuario autoevalúa (spec: practice-session), same order after recomposing
    @Test
    fun `given a recomposed batch in the same order when answering then it cannot be reverted`() = runTest {
        // Given: the unlocked pack has no phrases, so only the batch outcome tells the recomposition apart
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val viewModel = loadedViewModel(practice, catalogOf("A", "B"))
        unlockPack()

        // When
        viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
        advanceUntilIdle()

        // Then
        practice.activeOrder() shouldBe listOf("B", "A")
        assertRevertUnavailable(viewModel, practice)
    }

    private fun TestScope.loadedViewModel(
        practice: FakePracticeRepository,
        catalog: CatalogLoadResult = catalogWithPack,
    ): PracticeSessionViewModel {
        val viewModel = sessionViewModelWith(
            practice = practice,
            catalogRepository = FakeCatalogRepository(catalog),
            environment = SessionEnvironment(entitlementRepository = entitlements),
        )
        advanceUntilIdle()
        viewModel.onAction(PracticeSessionAction.Reveal)
        return viewModel
    }

    private fun unlockPack() {
        entitlements.setEntitlements(Entitlements(unlocked = setOf(PackId("travel")), pending = emptySet()))
    }

    private suspend fun TestScope.assertRevertUnavailable(
        viewModel: PracticeSessionViewModel,
        practice: FakePracticeRepository,
    ) {
        val shown = viewModel.practicing()
        shown.canRevertLastAnswer shouldBe false
        // The batch was recomposed: its outcome starts from zero
        shown.hits shouldBe 0
        val orderBefore = practice.activeOrder()

        viewModel.onAction(PracticeSessionAction.RevertLastAnswer)
        advanceUntilIdle()

        viewModel.practicing() shouldBe shown
        practice.activeOrder() shouldBe orderBefore
    }
}
