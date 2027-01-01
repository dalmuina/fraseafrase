package com.dalmuina.fraseafrase.core.domain.spacedrepetition

/**
 * Nivel de consolidación de una frase, entero entre 0 y [MAX_LEVEL] inclusive (ADR-0012, ADR-0037).
 * El nivel 0 significa frase nueva o en aprendizaje. Fuera de rango es un error de programación,
 * por eso se lanza [IllegalArgumentException] y no se modela como fallo esperable.
 */
@JvmInline
value class Level(val value: Int) {

    init {
        require(value in 0..MAX_LEVEL) { "Level must be between 0 and $MAX_LEVEL, received $value" }
    }

    companion object {
        const val MAX_LEVEL = 4
    }
}
