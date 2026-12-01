package com.dalmuina.fraseafrase.core.domain.catalog

import javax.inject.Inject

/**
 * The catalog phrases of a target language that come from an unlocked source, in catalog order. Losing the
 * entitlement of a pack only removes its phrases; a catalog failure is returned as is (ADR-0033).
 */
class ObtainUnlockedCatalogPhrases @Inject constructor(
    private val obtainCatalogPhrases: ObtainCatalogPhrasesForActiveLanguage,
    private val obtainUnlockedSources: ObtainUnlockedSources,
) {

    suspend operator fun invoke(targetLocale: LanguageTag): CatalogLoadResult =
        when (val loaded = obtainCatalogPhrases(targetLocale)) {
            is CatalogLoadResult.Failed -> loaded
            is CatalogLoadResult.Loaded -> {
                val unlocked = obtainUnlockedSources()
                CatalogLoadResult.Loaded(loaded.phrases.filter { it.catalogSource in unlocked })
            }
        }
}
