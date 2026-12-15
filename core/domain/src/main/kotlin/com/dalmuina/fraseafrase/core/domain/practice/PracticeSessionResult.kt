package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadError
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Streak

/**
 * Resultado de leer la sesión de práctica: la tanda con su texto, o el motivo por el que no se puede practicar.
 * Todos los casos son esperables: ninguno lanza excepción.
 */
sealed interface PracticeSessionResult {

    /**
     * Tanda activa con su texto, en el orden de la tanda. [isComplete] es si el usuario ya ha dado una vuelta
     * completa a la lista circular, es decir, si todas sus frases están respondidas (spec `practice-session`,
     * "Mensaje de tanda completada y generación de sesión"). [batchOutcome] es el desglose de aciertos, fallos
     * y subidas de nivel acumulado de esta misma tanda, que el mensaje de tanda completada muestra junto con
     * [isComplete]. Calcularlo no modifica la tanda, sus rachas ni el progreso.
     */
    data class Ready(
        val items: List<PracticeItem>,
        val isComplete: Boolean,
        val batchOutcome: BatchOutcome,
    ) : PracticeSessionResult

    /** El nivel CEFR elegido no tiene frases en el catálogo: no hay nada que practicar (ADR-0026). */
    data object NothingToPractice : PracticeSessionResult

    /**
     * El catálogo no se puede cargar, así que no se puede mostrar ninguna frase. Se llama distinto de
     * `ActiveBatchResult.CatalogUnavailable` a propósito, para no confundirlos en los `when`.
     */
    data class CatalogFailed(val error: CatalogLoadError) : PracticeSessionResult
}

/**
 * Frase de la tanda lista para mostrar: textos en el idioma de origen y de destino, racha dentro de la tanda y
 * nivel de consolidación. [displayedTarget] es el texto que se muestra y [target] el que lee el TTS (ADR-0036).
 * [packName] es el nombre del paquete del que viene la frase (su id si no está registrado) y `null` si es de la base.
 */
data class PracticeItem(
    val id: PhraseId,
    val source: String,
    val target: String,
    val targetLocale: LanguageTag,
    val cefrLevel: CefrLevel,
    val streak: Streak,
    val level: Level,
    val catalogSource: PhraseSource = PhraseSource.Base,
    val isNew: Boolean = false,
    val romanization: String? = null,
    val packName: String? = null,
) {

    val displayedTarget: String
        get() = romanization ?: target
}
