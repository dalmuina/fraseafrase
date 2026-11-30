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
        val excluded = sourceFilterRepository.excludedSources()
        val updated = if (active) {
            excluded - source
        } else {
            val effective = obtainEffectiveSources()
            if (effective == setOf(source)) return SetSourceResult.RejectedLastActiveSource
            // With every unlocked source excluded they are all effective, so they must stop being excluded.
            (excluded - effective) + source
        }
        sourceFilterRepository.saveExcludedSources(updated)
        return SetSourceResult.Applied
    }
}
