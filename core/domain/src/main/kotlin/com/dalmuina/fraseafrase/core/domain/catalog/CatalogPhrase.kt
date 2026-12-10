package com.dalmuina.fraseafrase.core.domain.catalog

import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId

/**
 * Frase del catálogo precargado (ADR-0012, ADR-0013): identificador, nivel CEFR, tema, locales BCP-47 y textos.
 * `target` es el texto en el idioma que se aprende y `source` el de tu idioma. Ningún campo lleva el nombre de un
 * idioma concreto (ADR-0003). El orden de la lista de catálogo se usa solo como desempate determinista.
 * `catalogSource` es la fuente de la que viene la frase (ADR-0033).
 * `revision` aumenta cuando la frase se sustituye por otra bajo el mismo id.
 * `romanization` es la transliteración opcional que se muestra en lugar de `target` (ADR-0036); el TTS y el texto de
 * origen usan siempre `target`.
 * Un texto vacío, una transliteración en blanco o una revisión menor que 1 es un dato inválido y lanza
 * [IllegalArgumentException].
 */
data class CatalogPhrase(
    val id: PhraseId,
    val level: CefrLevel,
    val topic: Topic,
    val targetLocale: LanguageTag,
    val sourceLocale: LanguageTag,
    val target: String,
    val source: String,
    val catalogSource: PhraseSource = PhraseSource.Base,
    val revision: Int = 1,
    val romanization: String? = null,
) {

    /** Texto del idioma que se aprende tal como se muestra al usuario. */
    val displayedTarget: String
        get() = romanization ?: target

    init {
        require(target.isNotBlank()) { "The target text cannot be blank" }
        require(source.isNotBlank()) { "The source text cannot be blank" }
        require(romanization == null || romanization.isNotBlank()) { "The romanization cannot be blank" }
        require(revision >= 1) { "revision must be at least 1, received $revision" }
    }
}
