package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import javax.inject.Inject

/**
 * The sources a batch is composed from: the unlocked ones minus those excluded in the source filter, or every
 * unlocked one when that leaves none. Excluding a pack without entitlement has no effect (spec `phrase-sources`).
 */
class ObtainEffectiveSources @Inject constructor(
    private val obtainUnlockedSources: ObtainUnlockedSources,
    private val sourceFilterRepository: SourceFilterRepository,
) {

    suspend operator fun invoke(): Set<PhraseSource> {
        val unlocked = obtainUnlockedSources()
        return (unlocked - sourceFilterRepository.excludedSources()).ifEmpty { unlocked }
    }
}
