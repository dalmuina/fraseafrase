package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.SelfAssessment
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Streak
import com.dalmuina.fraseafrase.core.testing.FakeClock
import com.dalmuina.fraseafrase.core.testing.FakePracticeDayRepository
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.aPhraseProgress
import com.dalmuina.fraseafrase.core.testing.anAnswerPhrase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class AnswerPhraseTest {

    private fun batchOf(vararg ids: String, sessionCount: Int = 5) = PracticeSnapshot(
        progress = ids.map { aPhraseProgress(id = it) },
        activeBatch = ActiveBatch(order = ids.map { PhraseId(it) }, capacity = BatchSize(10)),
        sessionCount = sessionCount,
    )

    // Scenario: Acierto mueve la frase al final (spec: practice-batch)
    @Test
    fun `given a batch of A, B and C when answering A with a hit then the order becomes B, C, A`() = runTest {
        // Given
        val practice = FakePracticeRepository(batchOf("A", "B", "C"))

        // When
        anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // Then
        practice.read().activeBatch?.order?.map { it.value } shouldBe listOf("B", "C", "A")
    }

    @Test
    fun `given a batch when answering a hit then the phrase streak grows and it counts as answered`() = runTest {
        // Given
        val practice = FakePracticeRepository(batchOf("A", "B"))

        // When
        anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // Then
        val answered = practice.read().progress.first { it.id.value == "A" }
        answered.streak.value shouldBe 1
        answered.answeredInBatch shouldBe true
    }

    // Scenario: Fallo con racha 0 baja un nivel y fija la sesión siguiente (spec: spaced-repetition, ADR-0024;
    // racha 0 por defecto en el builder)
    @Test
    fun `given a level 2 phrase when answering with a miss then its level drops and dueAtSession is next session`() =
        runTest {
            // Given: contador de sesiones en 5, frase A de nivel 2
            val progress = aPhraseProgress(id = "A", level = Level(2), dueAtSession = 20)
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(progress, aPhraseProgress(id = "B")),
                    activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                    sessionCount = 5,
                ),
            )

            // When
            anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.MISS)

            // Then
            val answered = practice.read().progress.first { it.id.value == "A" }
            answered.level shouldBe Level(1)
            answered.dueAtSession shouldBe 6
        }

    // Scenario: Responder la frase sustituida parte del nivel 0 (spec: practice-batch)
    @Test
    fun `given a restarted replaced phrase when answering with a hit then it starts from level 0`() = runTest {
        // Given: B practised on revision 1, already restarted at revision 2, in session 9
        val outdated = PracticeSnapshot(
            progress = listOf(aPhraseProgress(id = "B", level = Level(3), streak = Streak(2), dueAtSession = 12)),
            activeBatch = ActiveBatch(order = listOf(PhraseId("B")), capacity = BatchSize(10)),
            sessionCount = 9,
        )
        val practice = FakePracticeRepository(outdated.restartingReplaced(mapOf(PhraseId("B") to 2)))

        // When
        anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("B"), SelfAssessment.HIT)

        // Then
        val answered = practice.read().progress.single()
        answered.level shouldBe Level(0)
        answered.streak shouldBe Streak(1)
        answered.revision shouldBe 2
    }

    // Scenario: Responder una frase que no está en la tanda (spec: practice-batch)
    @Test
    fun `given a batch of A and B when answering C then throws IllegalArgumentException`() = runTest {
        // Given
        val practice = FakePracticeRepository(batchOf("A", "B"))

        // When / Then
        shouldThrow<IllegalArgumentException> {
            anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("C"), SelfAssessment.HIT)
        }
    }

    @Test
    fun `given no active batch when answering then throws IllegalArgumentException`() = runTest {
        // Given
        val practice = FakePracticeRepository()

        // When / Then
        shouldThrow<IllegalArgumentException> {
            anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)
        }
    }

    // Scenario: Un fallo cuenta como práctica (spec: study-reminder)
    @Test
    fun `given no practice recorded when answering with a miss then today's local date is recorded`() = runTest {
        // Given: 00:30 on 2027-01-10 at UTC+1, still 2027-01-09 in UTC
        val practiceDays = FakePracticeDayRepository()
        val clock = FakeClock(ZonedDateTime.of(2027, 1, 10, 0, 30, 0, 0, ZoneOffset.ofHours(1)))
        val answerPhrase = anAnswerPhrase(FakePracticeRepository(batchOf("A", "B")), practiceDays, clock)

        // When
        answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.MISS)

        // Then
        practiceDays.lastPracticeDay() shouldBe LocalDate.of(2027, 1, 10)
    }

    // Scenario: Autoevaluación rechazada (spec: study-reminder)
    @Test
    fun `given a phrase outside the active batch when answering it then no practice day is recorded`() = runTest {
        // Given
        val practiceDays = FakePracticeDayRepository()
        val answerPhrase = anAnswerPhrase(FakePracticeRepository(batchOf("A", "B")), practiceDays)

        // When
        shouldThrow<IllegalArgumentException> {
            answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("C"), SelfAssessment.HIT)
        }

        // Then
        practiceDays.lastPracticeDay() shouldBe null
    }

    // Scenario: AnswerPhrase expone el nivel resultante (spec: practice-batch)
    @Test
    fun `given a hit that certifies the phrase when answering then it returns the new level`() = runTest {
        // Given: streak a una de certificar, nivel 0
        val progress = aPhraseProgress(id = "A", level = Level(0), streak = Streak(2))
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(progress, aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 5,
            ),
        )

        // When
        val result = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // Then
        result.resultingLevel shouldBe Level(1)
    }

    @Test
    fun `given a hit that does not certify the phrase when answering then it returns the same level`() = runTest {
        // Given: streak lejos de certificar, nivel 2
        val progress = aPhraseProgress(id = "A", level = Level(2), streak = Streak(0))
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(progress, aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 5,
            ),
        )

        // When
        val result = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // Then
        result.resultingLevel shouldBe Level(2)
    }

    @Test
    fun `given a miss on a phrase with level 1 or higher when answering then it returns the dropped level`() =
        runTest {
            // Given: nivel 2
            val progress = aPhraseProgress(id = "A", level = Level(2))
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(progress, aPhraseProgress(id = "B")),
                    activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                    sessionCount = 5,
                ),
            )

            // When
            val result = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.MISS)

            // Then
            result.resultingLevel shouldBe Level(1)
        }

    @Test
    fun `given a miss on a phrase at level 0 when answering then it returns level 0`() = runTest {
        // Given: nivel 0
        val progress = aPhraseProgress(id = "A", level = Level(0))
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(progress, aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 5,
            ),
        )

        // When
        val result = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.MISS)

        // Then
        result.resultingLevel shouldBe Level(0)
    }

    // Scenario: Certificar de nuevo en nivel máximo se mantiene en 4 (ADR-0037)
    @Test
    fun `given a hit that certifies the phrase at max level when answering then it returns level 4`() = runTest {
        // Given: nivel máximo, streak a una de certificar de nuevo
        val progress = aPhraseProgress(id = "A", level = Level(4), streak = Streak(2))
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(progress, aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 5,
            ),
        )

        // When
        val result = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // Then
        result.resultingLevel shouldBe Level(4)
    }

    // Scenario: El mensaje muestra el desglose de aciertos, fallos y subidas de nivel (spec: practice-session)
    @Test
    fun `given a hit, a miss and a leveling hit when answering then the outcome counts 2 hits, 1 miss, 1 level up`() =
        runTest {
            // Given: A con racha 0 (un acierto no certifica), B cualquiera, y C a una racha de certificar
            val progressA = aPhraseProgress(id = "A", level = Level(1), streak = Streak(0))
            val progressB = aPhraseProgress(id = "B", level = Level(1))
            val progressC = aPhraseProgress(id = "C", level = Level(2), streak = Streak(2))
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(progressA, progressB, progressC),
                    activeBatch = ActiveBatch(
                        order = listOf(PhraseId("A"), PhraseId("B"), PhraseId("C")),
                        capacity = BatchSize(10),
                    ),
                    sessionCount = 5,
                ),
            )
            val answerPhrase = anAnswerPhrase(practice)

            // When: A acierta sin subir de nivel, B falla, y C acierta certificando de nivel 2 a nivel 3
            answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)
            answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("B"), SelfAssessment.MISS)
            answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("C"), SelfAssessment.HIT)

            // Then
            practice.read().batchOutcome shouldBe BatchOutcome(hits = 2, misses = 1, levelUps = 1)
        }

    // Scenario: Revertir un fallo restaura el nivel, la racha y el vencimiento anteriores (spec: spaced-repetition)
    // El fallo lleva nivel 3 racha 0 a nivel 2 racha 2 (ADR-0024); el deshacer expone el progreso previo.
    @Test
    fun `given a miss on a level 3 phrase when answering then undo exposes the progress before the miss`() =
        runTest {
            // Given: nivel 3, racha 0, dueAtSession 5, sesión actual 10
            val progress = aPhraseProgress(id = "A", level = Level(3), streak = Streak(0), dueAtSession = 5)
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(progress, aPhraseProgress(id = "B")),
                    activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                    sessionCount = 10,
                ),
            )

            // When
            val result = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.MISS)

            // Then
            result.undo.phraseId shouldBe PhraseId("A")
            result.undo.progressBefore shouldBe progress
        }
}
