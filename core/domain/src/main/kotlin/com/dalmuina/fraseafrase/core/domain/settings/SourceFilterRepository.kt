package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource

/**
 * Puerto del filtro de fuentes del usuario, guardado como el conjunto de fuentes excluidas y común a todos los
 * idiomas destino (spec `user-settings`, "Persistencia del filtro de fuentes"). Una fuente: DataStore. Sin nada
 * guardado o con un valor ilegible, no hay ninguna fuente excluida.
 */
interface SourceFilterRepository {

    suspend fun excludedSources(): Set<PhraseSource>

    /** Sustituye el conjunto de fuentes excluidas. */
    suspend fun saveExcludedSources(sources: Set<PhraseSource>)
}
