package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterRepository

/** Fake en memoria de [SourceFilterRepository]. */
class FakeSourceFilterRepository(initialExcluded: Set<PhraseSource> = emptySet()) : SourceFilterRepository {

    private var excluded = initialExcluded

    override suspend fun excludedSources(): Set<PhraseSource> = excluded

    override suspend fun saveExcludedSources(sources: Set<PhraseSource>) {
        excluded = sources
    }
}
