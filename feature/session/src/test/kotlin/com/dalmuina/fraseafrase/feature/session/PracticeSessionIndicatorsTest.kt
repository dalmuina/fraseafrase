package com.dalmuina.fraseafrase.feature.session

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.SelfAssessment
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** Pruebas de las marcas "Nueva" y "Paquete" del elemento actual (spec: phrase-indicators). */
@OptIn(ExperimentalCoroutinesApi::class)
class PracticeSessionIndicatorsTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension(StandardTestDispatcher())

    private suspend fun TestScope.answerAAndB(
        viewModel: PracticeSessionViewModel,
        first: SelfAssessment,
        second: SelfAssessment = SelfAssessment.HIT,
    ) {
        viewModel.onAction(PracticeSessionAction.Reveal)
        viewModel.onAction(PracticeSessionAction.Answer(first))
        advanceUntilIdle()
        viewModel.onAction(PracticeSessionAction.Reveal)
        viewModel.onAction(PracticeSessionAction.Answer(second))
        advanceUntilIdle()
    }

    // Scenario: Tras un primer acierto la frase muestra "sin rango" (spec: phrase-indicators)
    // Scenario: La primera autoevaluación no muestra transición de insignia (spec: phrase-indicators)
    @Test
    fun `given a never answered phrase when it is hit and the batch comes back then it is no longer new`() = runTest {
        // Given: tanda A (sin registro) y B
        val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
        val viewModel = sessionViewModel(practice, catalogOf("A", "B"))
        advanceUntilIdle()
        viewModel.practicing().current.isNew shouldBe true

        // When: acierto de A (la pantalla pasa a B sin transición) y de B
        viewModel.onAction(PracticeSessionAction.Reveal)
        viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
        advanceUntilIdle()
        viewModel.practicing().current.id.value shouldBe "B"
        viewModel.practicing().badgeChange shouldBe null
        viewModel.onAction(PracticeSessionAction.Reveal)
        viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
        advanceUntilIdle()

        // Then: vuelve A, ya no nueva
        viewModel.practicing().current.id.value shouldBe "A"
        viewModel.practicing().current.isNew shouldBe false
    }

    // Scenario: Tras un primer fallo la frase muestra "sin rango" (spec: phrase-indicators)
    @Test
    fun `given a never answered phrase when it is missed and the batch comes back then it is no longer new`() =
        runTest {
            // Given
            val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
            val viewModel = sessionViewModel(practice, catalogOf("A", "B"))
            advanceUntilIdle()

            // When
            answerAAndB(viewModel, first = SelfAssessment.MISS)

            // Then
            viewModel.practicing().current.id.value shouldBe "A"
            viewModel.practicing().current.isNew shouldBe false
        }

    // Scenario: La marca de paquete cambia con la frase mostrada (spec: phrase-indicators)
    @Test
    fun `given a pack phrase followed by a base phrase when answering the first then the pack source is gone`() =
        runTest {
            // Given: A de paquete y B de la base
            val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
            val catalog = loaded(
                aCatalogPhrase(id = "A", catalogSource = PhraseSource.Pack(PackId("pack"))),
                aCatalogPhrase(id = "B"),
            )
            val viewModel = sessionViewModel(practice, catalog)
            advanceUntilIdle()
            viewModel.practicing().current.catalogSource shouldBe PhraseSource.Pack(PackId("pack"))

            // When
            viewModel.onAction(PracticeSessionAction.Reveal)
            viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
            advanceUntilIdle()

            // Then
            viewModel.practicing().current.catalogSource shouldBe PhraseSource.Base
        }
}
