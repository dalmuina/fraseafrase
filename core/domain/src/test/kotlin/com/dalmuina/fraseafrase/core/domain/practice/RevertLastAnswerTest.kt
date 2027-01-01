package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.SelfAssessment
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Streak
import com.dalmuina.fraseafrase.core.testing.FakePracticeDayRepository
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.aPhraseProgress
import com.dalmuina.fraseafrase.core.testing.anAnswerHistory
import com.dalmuina.fraseafrase.core.testing.anAnswerPhrase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalDate

class RevertLastAnswerTest {

    // Scenario: Revertir un acierto que certificó restaura el nivel y la racha anteriores (spec: spaced-repetition)
    // Scenario: Revertir un acierto devuelve la frase a su posición original (spec: practice-batch)
    @Test
    fun `given a batch of A B where A was the last answer then reverting restores its progress and position`() =
        runTest {
            // Given: A con nivel 1, racha 2, dueAtSession 9; autoevaluación de acierto, sesión actual 10
            val progressBefore = aPhraseProgress(id = "A", level = Level(1), streak = Streak(2), dueAtSession = 9)
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(progressBefore, aPhraseProgress(id = "B")),
                    activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                    sessionCount = 10,
                ),
            )
            val outcome = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

            // When
            RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), outcome.undo)

            // Then
            val snapshot = practice.read()
            snapshot.activeBatch?.order shouldContainExactly listOf(PhraseId("A"), PhraseId("B"))
            snapshot.progress.first { it.id.value == "A" } shouldBe progressBefore
        }

    // Scenario: Revertir no borra la fecha (spec: study-reminder)
    @Test
    fun `given an answer recorded on 2027-01-10 when reverting it then the practice day is kept`() = runTest {
        // Given
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(aPhraseProgress(id = "A")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A")), capacity = BatchSize(10)),
                sessionCount = 10,
            ),
        )
        val practiceDays = FakePracticeDayRepository()
        val outcome = anAnswerPhrase(practice, practiceDays)
            .invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // When
        RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), outcome.undo)

        // Then
        practiceDays.lastPracticeDay() shouldBe LocalDate.of(2027, 1, 10)
    }

    // Scenario: Revertir un fallo restaura el registro de respuestas (spec: spaced-repetition)
    @Test
    fun `given a miss when reverting it then the answer history is restored`() = runTest {
        // Given: A answered at session 9 (2 in a row), missed at session 8; current session 10
        val historyBefore = anAnswerHistory(9, consecutiveSessions = 2, lastMissSession = 8)
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(aPhraseProgress(id = "A").copy(answerHistory = historyBefore)),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A")), capacity = BatchSize(10)),
                sessionCount = 10,
            ),
        )
        val outcome = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.MISS)
        practice.read().progress.single().answerHistory shouldBe
            anAnswerHistory(10, consecutiveSessions = 3, lastMissSession = 10)

        // When
        RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), outcome.undo)

        // Then
        practice.read().progress.single().answerHistory shouldBe historyBefore
    }

    // Scenario: Una frase revertida no cuenta en el desglose (spec: practice-session)
    @Test
    fun `given a hit when reverting it then the batch outcome returns to zero`() = runTest {
        // Given: tanda de A y B, A respondida con acierto
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(aPhraseProgress(id = "A"), aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 10,
            ),
        )
        val outcome = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // When: se revierte esa autoevaluación
        RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), outcome.undo)

        // Then: el desglose no cuenta la autoevaluación revertida
        practice.read().batchOutcome shouldBe BatchOutcome(hits = 0, misses = 0, levelUps = 0)
    }

    // Scenario: Una frase revertida no cuenta en el desglose (spec: practice-session)
    @Test
    fun `given a reverted hit and a miss when answering the hit again then the outcome counts 1 hit and 1 miss`() =
        runTest {
            // Given: tanda de A y B, A respondida con acierto y después revertida, y B respondida con fallo
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(aPhraseProgress(id = "A"), aPhraseProgress(id = "B")),
                    activeBatch = ActiveBatch(
                        order = listOf(PhraseId("A"), PhraseId("B")),
                        capacity = BatchSize(10),
                    ),
                    sessionCount = 10,
                ),
            )
            val answerPhrase = anAnswerPhrase(practice)
            val firstOutcome = answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)
            RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), firstOutcome.undo)
            answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("B"), SelfAssessment.MISS)

            // When: se responde A de nuevo con acierto
            answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

            // Then: el desglose no cuenta la autoevaluación revertida de A
            practice.read().batchOutcome shouldBe BatchOutcome(hits = 1, misses = 1, levelUps = 0)
        }

    // Scenario: Una frase revertida no cuenta en el desglose (spec: practice-session)
    @Test
    fun `given a hit that levels up when reverting it then the level up is undone too`() = runTest {
        // Given: A a una racha de certificar, de nivel 2 a nivel 3
        val progress = aPhraseProgress(id = "A", level = Level(2), streak = Streak(2))
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(progress, aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 10,
            ),
        )
        val outcome = anAnswerPhrase(practice).invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)

        // When
        RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), outcome.undo)

        // Then: la subida de nivel también se deshace
        practice.read().batchOutcome shouldBe BatchOutcome(hits = 0, misses = 0, levelUps = 0)
    }

    // Scenario: La reversión no se acumula (spec: spaced-repetition)
    @Test
    fun `given A was answered and then B when reverting A then throws IllegalArgumentException`() = runTest {
        // Given: tanda A, B; se autoevalúa A y después B, la autoevaluación más reciente es la de B
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(aPhraseProgress(id = "A"), aPhraseProgress(id = "B")),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A"), PhraseId("B")), capacity = BatchSize(10)),
                sessionCount = 10,
            ),
        )
        val answerPhrase = anAnswerPhrase(practice)
        val outcomeA = answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("A"), SelfAssessment.HIT)
        answerPhrase.invoke(LanguageTag("pt-PT"), PhraseId("B"), SelfAssessment.HIT)

        // When / Then
        shouldThrow<IllegalArgumentException> {
            RevertLastAnswer(practice).invoke(LanguageTag("pt-PT"), outcomeA.undo)
        }
    }
}
