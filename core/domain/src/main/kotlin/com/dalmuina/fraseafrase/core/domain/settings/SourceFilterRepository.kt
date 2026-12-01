package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource

/**
 * Port of the user's source filter, stored as the set of excluded sources and shared by every target language (spec
 * `user-settings`, "Persistencia del filtro de fuentes"). One source: DataStore. With nothing stored or an unreadable
 * value, no source is excluded.
 */
interface SourceFilterRepository {

    suspend fun excludedSources(): Set<PhraseSource>

    /** Replaces the set of excluded sources. */
    suspend fun saveExcludedSources(sources: Set<PhraseSource>)
}
