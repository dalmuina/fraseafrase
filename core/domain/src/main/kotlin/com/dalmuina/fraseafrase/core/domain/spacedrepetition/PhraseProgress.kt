package com.dalmuina.fraseafrase.core.domain.spacedrepetition

/**
 * Frase dentro de la tanda activa (ADR-0012, ADR-0017). Inmutable y con invariantes validadas al
 * construirla: el nivel y la racha son no negativos (impuesto por sus propios tipos) y [dueAtSession]
 * (la sesión generada a partir de la cual vuelve a estar disponible) no puede ser negativo.
 * [revision] es la revisión de la frase del catálogo a la que pertenece el progreso; empieza en 1.
 *
 * Un estado incoherente es un error de programación, por eso se lanza [IllegalArgumentException].
 */
data class PhraseProgress(
    val id: PhraseId,
    val level: Level,
    val streak: Streak,
    val answeredInBatch: Boolean,
    val dueAtSession: Int,
    val answerHistory: AnswerHistory? = null,
    val revision: Int = 1,
) {

    init {
        require(dueAtSession >= 0) { "dueAtSession must not be negative, received $dueAtSession" }
        require(revision >= 1) { "revision must be at least 1, received $revision" }
    }

    /** Certificada si su racha alcanza [CERTIFICATION_STREAK]. */
    val isCertified: Boolean
        get() = streak.value >= CERTIFICATION_STREAK

    /**
     * Pendiente en la sesión [currentSession] si [dueAtSession] es igual o anterior a ella, sin
     * excepción de nivel: una frase de nivel 0 recién fallada también puede estar pendiente.
     * Es una función pura: la sesión llega como dato, nunca de un contador externo.
     */
    fun isPendingAtSession(currentSession: Int): Boolean = dueAtSession <= currentSession

    /**
     * Vigente frente a la revisión [catalogRevision] del catálogo si no es anterior a ella. Una revisión
     * guardada mayor también cuenta: nunca se reinicia por volver a una revisión inferior.
     */
    fun isCurrentAt(catalogRevision: Int): Boolean = revision >= catalogRevision

    /** La misma frase como nueva en la revisión [revision]; conserva si ya se respondió en la tanda. */
    fun restartedAt(revision: Int): PhraseProgress = PhraseProgress(
        id = id,
        level = Level(0),
        streak = Streak(0),
        answeredInBatch = answeredInBatch,
        dueAtSession = 0,
        revision = revision,
    )

    /**
     * Registra la autoevaluación de esta frase en la sesión generada [currentSession] y resuelve al
     * instante (ADR-0025, que sustituye a ADR-0017): un acierto que lleva la racha a
     * [CERTIFICATION_STREAK] certifica la frase (sube de nivel, racha a 0, enfriamiento del nuevo nivel);
     * un acierto que no certifica espera la espera intra-nivel del nivel actual
     * ([ReviewSchedule.withinLevelWaitFor], ADR-0025); un fallo con racha mayor que 0 le resta 1 a la
     * racha sin cambiar de nivel; un fallo con racha 0 baja el nivel en 1 (si era mayor que 0) y deja la
     * racha a un acierto de recertificar ([CERTIFICATION_STREAK] - 1) (ADR-0024). Todo fallo fija la
     * sesión siguiente.
     * Excepción (ADR-0026): un acierto sobre una frase aún no pendiente en [currentSession] (repaso
     * adelantado, o ya respondida en la misma sesión) solo la marca como respondida; nivel, racha y
     * [dueAtSession] no cambian. Un fallo sobre ella se resuelve como cualquier otro.
     * Cualquiera que sea el resultado, también en el repaso adelantado, actualiza [answerHistory]
     * (ADR-0027).
     * Es una función pura: la sesión llega como dato.
     */
    fun record(assessment: SelfAssessment, currentSession: Int): PhraseProgress {
        val resolved = when (assessment) {
            SelfAssessment.HIT -> recordHit(currentSession)
            SelfAssessment.MISS -> recordMiss(currentSession)
        }
        val missed = assessment == SelfAssessment.MISS
        return resolved.copy(answerHistory = answerHistory.afterAnswer(currentSession, missed))
    }

    private fun recordHit(currentSession: Int): PhraseProgress = when {
        !isPendingAtSession(currentSession) -> copy(answeredInBatch = true)
        streak.afterHit().value < CERTIFICATION_STREAK -> copy(
            streak = streak.afterHit(),
            answeredInBatch = true,
            dueAtSession = currentSession + ReviewSchedule.withinLevelWaitFor(level),
        )
        else -> certify(currentSession)
    }

    private fun certify(currentSession: Int): PhraseProgress {
        val updatedLevel = Level(minOf(level.value + 1, Level.MAX_LEVEL))
        return copy(
            level = updatedLevel,
            streak = Streak(0),
            answeredInBatch = true,
            dueAtSession = currentSession + ReviewSchedule.cooldownSessionsFor(updatedLevel),
        )
    }

    private fun recordMiss(currentSession: Int): PhraseProgress {
        val dropsLevel = streak.value == 0 && level.value >= 1
        return copy(
            level = if (dropsLevel) Level(level.value - 1) else level,
            streak = if (dropsLevel) Streak(CERTIFICATION_STREAK - 1) else streak.afterMiss(),
            answeredInBatch = true,
            dueAtSession = currentSession + 1,
        )
    }

    companion object {
        /** Racha mínima para certificar una frase (ADR-0012). */
        const val CERTIFICATION_STREAK = 3
    }
}
