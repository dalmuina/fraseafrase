package com.dalmuina.fraseafrase.feature.session

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.SelfAssessment
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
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
    fun `given phrases of two packs and the base when answering then the pack name follows the shown phrase`() =
        runTest {
            // Given: A de "Viajes", B de "Negocios" y C de la base
            val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B", "C")))
            val catalog = loaded(
                aCatalogPhrase(id = "A", catalogSource = PhraseSource.Pack(PackId("travel"))),
                aCatalogPhrase(id = "B", catalogSource = PhraseSource.Pack(PackId("business"))),
                aCatalogPhrase(id = "C"),
            )
            val packs = FakePackRepository(
                listOf(Pack(PackId("travel"), "Viajes"), Pack(PackId("business"), "Negocios")),
            )
            val viewModel = sessionViewModelWith(
                practice,
                FakeCatalogRepository(catalog),
                environment = SessionEnvironment(packRepository = packs),
            )
            advanceUntilIdle()
            viewModel.practicing().current.packName shouldBe "Viajes"

            // When / Then
            viewModel.onAction(PracticeSessionAction.Reveal)
            viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
            advanceUntilIdle()
            viewModel.practicing().current.packName shouldBe "Negocios"
            viewModel.onAction(PracticeSessionAction.Reveal)
            viewModel.onAction(PracticeSessionAction.Answer(SelfAssessment.HIT))
            advanceUntilIdle()
            viewModel.practicing().current.packName shouldBe null
        }

    // Scenario: El nombre se actualiza al cambiar el idioma del dispositivo (spec: phrase-indicators)
    @Test
    fun `given a pack phrase shown when the registered pack name changes and resuming then the name is updated`() =
        runTest {
            // Given
            val practice = FakePracticeRepository(activeBatchSnapshot(order = listOf("A", "B")))
            val catalog = loaded(
                aCatalogPhrase(id = "A", catalogSource = PhraseSource.Pack(PackId("travel"))),
                aCatalogPhrase(id = "B"),
            )
            val packs = FakePackRepository(listOf(Pack(PackId("travel"), "Viajes")))
            val viewModel = sessionViewModelWith(
                practice,
                FakeCatalogRepository(catalog),
                environment = SessionEnvironment(packRepository = packs),
            )
            advanceUntilIdle()
            viewModel.practicing().current.packName shouldBe "Viajes"

            // When: el nombre registrado cambia con el mismo texto de origen
            packs.registeredPacks = listOf(Pack(PackId("travel"), "Travel"))
            viewModel.onAction(PracticeSessionAction.Resume)
            advanceUntilIdle()

            // Then
            viewModel.practicing().current.packName shouldBe "Travel"
        }
}
