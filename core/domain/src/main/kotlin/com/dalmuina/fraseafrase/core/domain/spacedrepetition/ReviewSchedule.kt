package com.dalmuina.fraseafrase.core.domain.spacedrepetition

/**
 * Cálculo del enfriamiento tras certificar una frase (ADR-0012, ADR-0017, ADR-0037). Los intervalos se cuentan
 * en sesiones generadas y dependen solo del nivel alcanzado: es una función pura, sin fecha ni reloj.
 */
object ReviewSchedule {

    // Sesiones de enfriamiento por nivel alcanzado. El nivel 0 nunca se alcanza al certificar.
    private val COOLDOWN_SESSIONS: Map<Int, Int> = mapOf(1 to 1, 2 to 2, 3 to 4, 4 to 8)

    /**
     * Devuelve el número de sesiones de enfriamiento para el [level] alcanzado al certificar.
     * Solo está definido para los niveles 1 a 4: certificar siempre sube a uno de ellos.
     */
    fun cooldownSessionsFor(level: Level): Int = requireNotNull(COOLDOWN_SESSIONS[level.value]) {
        "No cooldown is defined for level ${level.value}"
    }

    /**
     * Número de sesiones que una frase que no certifica espera dentro de su nivel (ADR-0025). Se deriva
     * de [cooldownSessionsFor] (la mitad, como mínimo 1) para que haya una sola fuente de verdad: el nivel
     * 0 no tiene enfriamiento y espera 1 sesión.
     */
    fun withinLevelWaitFor(level: Level): Int = maxOf(1, (COOLDOWN_SESSIONS[level.value] ?: 0) / 2)
}
