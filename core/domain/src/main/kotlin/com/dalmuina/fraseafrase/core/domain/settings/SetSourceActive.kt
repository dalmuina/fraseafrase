package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import javax.inject.Inject

/**
 * Activates (stops excluding) or deactivates (excludes) a source of the filter. Deactivating the only
 * effective source is rejected without saving (spec `phrase-sources`).
 */
class SetSourceActive @Inject constructor(
    private val sourceFilterRepository: SourceFilterRepository,
    private val obtainEffectiveSources: ObtainEffectiveSources,
) {

    suspend operator fun invoke(source: PhraseSource, active: Boolean): SetSourceResult {
        if (!active && obtainEffectiveSources() == setOf(source)) return SetSourceResult.RejectedLastActiveSource
        val excluded = sourceFilterRepository.excludedSources()
        sourceFilterRepository.saveExcludedSources(if (active) excluded - source else excluded + source)
        return SetSourceResult.Applied
    }
}
