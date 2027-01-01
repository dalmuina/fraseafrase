package com.dalmuina.fraseafrase.core.domain.spacedrepetition

import com.dalmuina.fraseafrase.core.testing.aPhraseProgress
import com.dalmuina.fraseafrase.core.testing.anAnswerHistory
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PhraseProgressTest {

    // Scenario: Racha de tres certifica la frase al cerrar (spec: Certificación por racha al cerrar la tanda)
    @Test
    fun `given a streak of 3 when checking certification then the phrase is certified`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(0),
            streak = Streak(3),
            answeredInBatch = true,
            dueAtSession = 0,
        )

        // When
        val certified = progress.isCertified

        // Then
        certified shouldBe true
    }

    // Scenario: Racha de dos no certifica la frase al cerrar (spec: Certificación por racha al cerrar la tanda)
    @Test
    fun `given a streak of 2 when checking certification then the phrase is not certified`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(0),
            streak = Streak(2),
            answeredInBatch = true,
            dueAtSession = 0,
        )

        // When
        val certified = progress.isCertified

        // Then
        certified shouldBe false
    }

    // Scenario: `dueAtSession` negativo se rechaza (spec: Invariantes de PhraseProgress con sesión de vencimiento)
    @Test
    fun `given a negative due at session when building the phrase then throws IllegalArgumentException`() {
        // When / Then
        shouldThrow<IllegalArgumentException> {
            PhraseProgress(
                id = PhraseId("p-1"),
                level = Level(0),
                streak = Streak(0),
                answeredInBatch = false,
                dueAtSession = -1,
            )
        }
    }

    // Scenario: Sesión igual al vencimiento está pendiente (spec: Frase pendiente de repaso por sesión)
    @Test
    fun `given a phrase due at session 12 when checking pending at session 12 then it is pending`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(2),
            streak = Streak(0),
            answeredInBatch = false,
            dueAtSession = 12,
        )

        // When
        val pending = progress.isPendingAtSession(12)

        // Then
        pending shouldBe true
    }

    // Scenario: Sesión anterior al vencimiento no está pendiente (spec: Frase pendiente de repaso por sesión)
    @Test
    fun `given a phrase due at session 12 when checking pending at session 11 then it is not pending`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(2),
            streak = Streak(0),
            answeredInBatch = false,
            dueAtSession = 12,
        )

        // When
        val pending = progress.isPendingAtSession(11)

        // Then
        pending shouldBe false
    }

    // Scenario: Una frase de nivel 0 recién fallada está pendiente en la sesión siguiente
    // (spec: Frase pendiente de repaso por sesión)
    @Test
    fun `given a level 0 phrase due at the next session when checking pending then it is pending`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(0),
            streak = Streak(0),
            answeredInBatch = true,
            dueAtSession = 11,
        )

        // When
        val pending = progress.isPendingAtSession(11)

        // Then
        pending shouldBe true
    }

    // Scenario: Fallo en nivel 3 baja a nivel 2 y fija la sesión siguiente (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 3 phrase with streak 0 when recording a miss then it is level 2 streak 2 due at 11`() {
        missed(level = 3, streak = 0) shouldBe expected(level = 2, streak = 2)
    }

    // Scenario: Fallo en nivel 1 baja a nivel 0 y fija la sesión siguiente (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 1 phrase with streak 0 when recording a miss then it is level 0 streak 2 due at 11`() {
        missed(level = 1, streak = 0) shouldBe expected(level = 0, streak = 2)
    }

    // Scenario: Fallo con racha 0 en nivel 5 baja a nivel 4 con racha 2 (spec: Resolución de la autoevaluación)
    // The scenario title predates ADR-0037: the top level is now 4.
    @Test
    fun `given a level 4 phrase with streak 0 when recording a miss then it is level 3 streak 2 due at 11`() {
        missed(level = 4, streak = 0) shouldBe expected(level = 3, streak = 2)
    }

    // Scenario: Fallo con racha mayor que 0 no baja de nivel (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 3 phrase with streak 2 when recording a miss then it is level 3 streak 1 due at 11`() {
        missed(level = 3, streak = 2) shouldBe expected(level = 3, streak = 1)
    }

    // Scenario: Fallo en nivel 0 no cambia el nivel pero sí fija la sesión siguiente
    // (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 0 phrase with streak 0 when recording a miss then it stays level 0 streak 0 due at 11`() {
        missed(level = 0, streak = 0) shouldBe expected(level = 0, streak = 0)
    }

    // Scenario: Fallo en nivel 0 con racha mayor que 0 resta uno a la racha (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 0 phrase with streak 2 when recording a miss then it is level 0 streak 1 due at 11`() {
        missed(level = 0, streak = 2) shouldBe expected(level = 0, streak = 1)
    }

    // Scenario: Fallo resta uno a la racha (spec: Racha persistente entre sesiones)
    @Test
    fun `given a level 2 phrase with streak 2 when recording a miss then it is level 2 streak 1 due at 11`() {
        missed(level = 2, streak = 2) shouldBe expected(level = 2, streak = 1)
    }

    // Scenario: Fallo reinicia la racha (spec: Racha persistente entre sesiones)
    @Test
    fun `given a level 2 phrase with streak 1 when recording a miss then it is level 2 streak 0 due at 11`() {
        missed(level = 2, streak = 1) shouldBe expected(level = 2, streak = 0)
    }

    private fun missed(level: Int, streak: Int): PhraseProgress = PhraseProgress(
        id = PhraseId("p-1"),
        level = Level(level),
        streak = Streak(streak),
        answeredInBatch = false,
        dueAtSession = 20,
    ).record(SelfAssessment.MISS, 10)

    private fun expected(level: Int, streak: Int): PhraseProgress = PhraseProgress(
        id = PhraseId("p-1"),
        level = Level(level),
        streak = Streak(streak),
        answeredInBatch = true,
        dueAtSession = 11,
        answerHistory = anAnswerHistory(10, lastMissSession = 10),
    )

    // Scenario: Acierto que certifica sube de nivel y entra en enfriamiento (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 1 phrase with streak 2 when recording a hit then it certifies to level 2 at session 12`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(1),
            streak = Streak(2),
            answeredInBatch = true,
            dueAtSession = 10,
        )

        // When
        val updated = progress.record(SelfAssessment.HIT, 10)

        // Then
        updated.level shouldBe Level(2)
        updated.streak shouldBe Streak(0)
        updated.dueAtSession shouldBe 12
    }

    // Scenario: Acierto que no certifica fija la sesión siguiente (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 1 phrase with streak 0 when recording a hit then it stays at level 1 due at session 11`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(1),
            streak = Streak(0),
            answeredInBatch = false,
            dueAtSession = 10,
        )

        // When
        val updated = progress.record(SelfAssessment.HIT, 10)

        // Then
        updated.level shouldBe Level(1)
        updated.streak shouldBe Streak(1)
        updated.dueAtSession shouldBe 11
    }

    // Scenario: Acierto que no certifica en nivel 3 espera dos sesiones
    // (spec: Acierto que no certifica en nivel 3 espera dos sesiones)
    @Test
    fun `given a level 3 phrase with streak 1 when a hit is recorded at session 10 then dueAtSession is 12`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(3),
            streak = Streak(1),
            answeredInBatch = false,
            dueAtSession = 10,
        )

        // When
        val updated = progress.record(SelfAssessment.HIT, 10)

        // Then
        updated.level shouldBe Level(3)
        updated.streak shouldBe Streak(2)
        updated.dueAtSession shouldBe 12
    }

    // Scenario: Acierto que no certifica en nivel 5 espera ocho sesiones
    // (spec: Acierto que no certifica en nivel 5 espera ocho sesiones)
    // The scenario title predates ADR-0037: level 4 waits 4 sessions within the level.
    @Test
    fun `given a level 4 phrase with streak 0 when a hit is recorded at session 10 then dueAtSession is 14`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(4),
            streak = Streak(0),
            answeredInBatch = false,
            dueAtSession = 10,
        )

        // When
        val updated = progress.record(SelfAssessment.HIT, 10)

        // Then
        updated.level shouldBe Level(4)
        updated.streak shouldBe Streak(1)
        updated.dueAtSession shouldBe 14
    }

    // Scenario: Certificar de nuevo en el nivel máximo lo mantiene (spec: Enfriamiento en sesiones tras certificar)
    @Test
    fun `given a level 4 phrase with streak 2 when recording a hit then it stays at level 4 due at session 18`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(4),
            streak = Streak(2),
            answeredInBatch = true,
            dueAtSession = 10,
        )

        // When
        val updated = progress.record(SelfAssessment.HIT, 10)

        // Then
        updated.level shouldBe Level(4)
        updated.streak shouldBe Streak(0)
        updated.dueAtSession shouldBe 18
    }

    // Scenario: Una frase nueva certificada por primera vez pasa a nivel 1 (spec: Resolución de la autoevaluación)
    @Test
    fun `given a level 0 phrase with streak 2 when recording a hit then it certifies to level 1 at session 11`() {
        // Given
        val progress = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(0),
            streak = Streak(2),
            answeredInBatch = true,
            dueAtSession = 0,
        )

        // When
        val updated = progress.record(SelfAssessment.HIT, 10)

        // Then
        updated.level shouldBe Level(1)
        updated.streak shouldBe Streak(0)
        updated.dueAtSession shouldBe 11
    }

    // Scenario: Acierto en repaso adelantado no suma (spec: Acierto sobre una frase aún no pendiente)
    @Test
    fun `given a phrase not yet due when recording a hit then only answeredInBatch changes`() {
        // Given
        val progress = notYetDue(level = 2, streak = 1)

        // When
        val updated = progress.record(SelfAssessment.HIT, 12)

        // Then
        updated shouldBe progress.copy(answeredInBatch = true, answerHistory = anAnswerHistory(12))
    }

    // Scenario: Acierto en repaso adelantado con racha 2 no certifica
    // (spec: Acierto sobre una frase aún no pendiente)
    @Test
    fun `given a phrase not yet due with streak 2 when recording a hit then it does not certify`() {
        // Given
        val progress = notYetDue(level = 1, streak = 2)

        // When
        val updated = progress.record(SelfAssessment.HIT, 12)

        // Then
        updated shouldBe progress.copy(answeredInBatch = true, answerHistory = anAnswerHistory(12))
    }

    // Scenario: Un segundo acierto en la misma sesión no suma (spec: Acierto sobre una frase aún no pendiente)
    @Test
    fun `given a phrase hit once in the session when recording a second hit then nothing else changes`() {
        // Given
        val hitOnce = PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(1),
            streak = Streak(0),
            answeredInBatch = false,
            dueAtSession = 10,
        ).record(SelfAssessment.HIT, 10)

        // When
        val hitTwice = hitOnce.record(SelfAssessment.HIT, 10)

        // Then
        hitTwice.level shouldBe Level(1)
        hitTwice.streak shouldBe Streak(1)
        hitTwice.dueAtSession shouldBe 11
    }

    // Scenario: Fallo en repaso adelantado cuenta (spec: Acierto sobre una frase aún no pendiente)
    @Test
    fun `given a phrase not yet due when recording a miss then it loses a streak and is due next session`() {
        // Given
        val progress = notYetDue(level = 2, streak = 1)

        // When
        val updated = progress.record(SelfAssessment.MISS, 12)

        // Then
        updated shouldBe progress.copy(
            streak = Streak(0),
            answeredInBatch = true,
            dueAtSession = 13,
            answerHistory = anAnswerHistory(12, lastMissSession = 12),
        )
    }

    // Scenario: La primera respuesta inicia el registro (spec: Registro de respuestas por frase)
    @Test
    fun `given a never answered phrase when recording a hit at session 7 then the history starts`() {
        // Given
        val progress = aPhraseProgress(dueAtSession = 7)

        // When
        val updated = progress.record(SelfAssessment.HIT, 7)

        // Then
        updated.answerHistory shouldBe anAnswerHistory(7, consecutiveSessions = 1, lastMissSession = null)
    }

    // Scenario: Responder en la sesión siguiente suma una sesión seguida (spec: Registro de respuestas por frase)
    @Test
    fun `given a phrase answered in the previous session when recording a hit then consecutive sessions add one`() {
        // Given
        val progress = answered(anAnswerHistory(6, consecutiveSessions = 3))

        // When
        val updated = progress.record(SelfAssessment.HIT, 7)

        // Then
        updated.answerHistory shouldBe anAnswerHistory(7, consecutiveSessions = 4)
    }

    // Scenario: Una segunda respuesta en la misma sesión no suma (spec: Registro de respuestas por frase)
    @Test
    fun `given a phrase answered in this session when recording again then consecutive sessions do not change`() {
        // Given
        val progress = answered(anAnswerHistory(7, consecutiveSessions = 4))

        // When
        val updated = progress.record(SelfAssessment.HIT, 7)

        // Then
        updated.answerHistory shouldBe anAnswerHistory(7, consecutiveSessions = 4)
    }

    // Scenario: Una sesión sin responderla reinicia las sesiones seguidas (spec: Registro de respuestas por frase)
    @Test
    fun `given a phrase skipped for a session when recording a hit then consecutive sessions restart at one`() {
        // Given
        val progress = answered(anAnswerHistory(4, consecutiveSessions = 5))

        // When
        val updated = progress.record(SelfAssessment.HIT, 7)

        // Then
        updated.answerHistory shouldBe anAnswerHistory(7, consecutiveSessions = 1)
    }

    // Scenario: Un fallo registra la sesión fallada (spec: Registro de respuestas por frase)
    @Test
    fun `given a phrase without misses when recording a miss at session 7 then the last miss is session 7`() {
        // Given
        val progress = answered(anAnswerHistory(6))

        // When
        val updated = progress.record(SelfAssessment.MISS, 7)

        // Then
        updated.answerHistory shouldBe anAnswerHistory(7, consecutiveSessions = 2, lastMissSession = 7)
    }

    // Scenario: Un acierto conserva la última sesión fallada (spec: Registro de respuestas por frase)
    @Test
    fun `given a phrase missed at session 5 when recording a hit then the last miss stays at session 5`() {
        // Given
        val progress = answered(anAnswerHistory(5, lastMissSession = 5))

        // When
        val updated = progress.record(SelfAssessment.HIT, 7)

        // Then
        updated.answerHistory shouldBe anAnswerHistory(7, consecutiveSessions = 1, lastMissSession = 5)
    }

    // Scenario: Un acierto en repaso adelantado también se registra (spec: Registro de respuestas por frase)
    @Test
    fun `given a phrase not yet due when recording a hit then only the history and answeredInBatch change`() {
        // Given
        val progress = aPhraseProgress(level = Level(2), streak = Streak(1), dueAtSession = 9)
            .copy(answerHistory = anAnswerHistory(6, consecutiveSessions = 1))

        // When
        val updated = progress.record(SelfAssessment.HIT, 7)

        // Then
        updated shouldBe progress.copy(
            answeredInBatch = true,
            answerHistory = anAnswerHistory(7, consecutiveSessions = 2),
        )
    }

    // Scenario: Una frase sustituida de la tanda activa se presenta como nueva, apoyo (spec: practice-batch)
    @Test
    fun `given no revision when building the progress then its revision is 1`() {
        // When
        val progress = notYetDue(level = 0, streak = 0)

        // Then
        progress.revision shouldBe 1
    }

    // Scenario: Una frase sustituida de la tanda activa se presenta como nueva, apoyo (spec: practice-batch)
    @Test
    fun `given a revision lower than 1 when building the progress then throws IllegalArgumentException`() {
        // Given
        val progress = notYetDue(level = 0, streak = 0)

        // When / Then
        shouldThrow<IllegalArgumentException> { progress.copy(revision = 0) }
    }

    // Scenario: El progreso de una revisión anterior no cuenta, apoyo (spec: practice-batch)
    @Test
    fun `given a stored revision lower than the catalog one when checking it then it is not current`() {
        // Given
        val progress = notYetDue(level = 3, streak = 1).copy(revision = 1)

        // When / Then
        progress.isCurrentAt(2) shouldBe false
    }

    // Scenario: Una revisión guardada mayor que la del catálogo cuenta como vigente (spec: practice-batch)
    @Test
    fun `given a stored revision equal or greater than the catalog one when checking it then it is current`() {
        // Given
        val progress = notYetDue(level = 3, streak = 1).copy(revision = 2)

        // When / Then
        progress.isCurrentAt(2) shouldBe true
        progress.isCurrentAt(1) shouldBe true
    }

    // Scenario: Una frase sustituida de la tanda activa se presenta como nueva, apoyo (spec: practice-batch)
    @Test
    fun `given a progress when restarting it at a revision then it is new and keeps being answered in the batch`() {
        // Given
        val progress = notYetDue(level = 3, streak = 2)
            .copy(answeredInBatch = true, answerHistory = anAnswerHistory(10, lastMissSession = 10))

        // When
        val restarted = progress.restartedAt(2)

        // Then
        restarted shouldBe PhraseProgress(
            id = PhraseId("p-1"),
            level = Level(0),
            streak = Streak(0),
            answeredInBatch = true,
            dueAtSession = 0,
            answerHistory = null,
            revision = 2,
        )
    }

    private fun answered(history: AnswerHistory): PhraseProgress =
        aPhraseProgress(level = Level(2), dueAtSession = 7).copy(answerHistory = history)

    private fun notYetDue(level: Int, streak: Int): PhraseProgress = PhraseProgress(
        id = PhraseId("p-1"),
        level = Level(level),
        streak = Streak(streak),
        answeredInBatch = false,
        dueAtSession = 14,
    )
}
