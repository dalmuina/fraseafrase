package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainCatalogPhrasesForActiveLanguage
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.settings.AppliedSettings
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.ComposeNextBatch
import javax.inject.Inject

/**
 * Genera la sesión siguiente en un único paso (ADR-0017, ADR-0026, design D4 de `repeat-by-session-counter`):
 * incrementa el contador de sesiones generadas y compone inmediatamente la tanda siguiente, a
 * partir del progreso ya resuelto (cada frase se resuelve al instante de su propia autoevaluación). No recibe
 * ningún aviso previo: al no haber expectativa que comprobar, no hay resultado de tipo "obsoleto". Sin tanda
 * activa, compone directamente.
 */
class GenerateSession @Inject constructor(
    private val practiceRepository: PracticeRepository,
    private val composeNextBatch: ComposeNextBatch,
    private val obtainCatalogPhrases: ObtainCatalogPhrasesForActiveLanguage,
    private val settingsRepository: SettingsRepository,
) {

    suspend operator fun invoke(targetLocale: LanguageTag): ActiveBatchResult {
        val catalog = when (val loaded = obtainCatalogPhrases(targetLocale)) {
            is CatalogLoadResult.Loaded -> loaded.phrases
            is CatalogLoadResult.Failed -> return ActiveBatchResult.CatalogUnavailable(loaded.error)
        }
        val settings = settingsRepository.settings(targetLocale)
        val result = practiceRepository.transact(targetLocale) { snapshot ->
            val nextSessionCount = snapshot.sessionCount + 1
            val cleared = snapshot.copy(activeBatch = null, sessionCount = nextSessionCount)
            composeNextBatchInto(composeNextBatch, cleared, catalog, settings, nextSessionCount)
        }
        if (result is ActiveBatchResult.Created) {
            val applied = AppliedSettings(settings, setOf(PhraseSource.Base))
            settingsRepository.recordAppliedSettings(targetLocale, applied)
        }
        return result
    }
}
