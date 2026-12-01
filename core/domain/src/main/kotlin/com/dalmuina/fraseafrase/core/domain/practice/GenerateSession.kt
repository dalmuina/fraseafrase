package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedCatalogPhrases
import com.dalmuina.fraseafrase.core.domain.settings.AppliedSettings
import com.dalmuina.fraseafrase.core.domain.settings.ObtainEffectiveSources
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.ComposeNextBatch
import javax.inject.Inject

/**
 * Genera la sesión siguiente en un único paso (ADR-0017, ADR-0026, design D4 de `repeat-by-session-counter`):
 * incrementa el contador de sesiones generadas y compone inmediatamente la tanda siguiente, a
 * partir del progreso ya resuelto (cada frase se resuelve al instante de su propia autoevaluación). No recibe
 * ningún aviso previo: al no haber expectativa que comprobar, no hay resultado de tipo "obsoleto". Sin tanda
 * activa, compone directamente. Compone solo con las fuentes efectivas y las registra como aplicadas (ADR-0033).
 */
class GenerateSession @Inject constructor(
    private val practiceRepository: PracticeRepository,
    private val composeNextBatch: ComposeNextBatch,
    private val obtainUnlockedCatalogPhrases: ObtainUnlockedCatalogPhrases,
    private val settingsRepository: SettingsRepository,
    private val obtainEffectiveSources: ObtainEffectiveSources,
) {

    suspend operator fun invoke(targetLocale: LanguageTag): ActiveBatchResult {
        val sources = obtainEffectiveSources()
        val catalog = when (val loaded = obtainUnlockedCatalogPhrases(targetLocale)) {
            is CatalogLoadResult.Loaded -> loaded.phrases.filter { it.catalogSource in sources }
            is CatalogLoadResult.Failed -> return ActiveBatchResult.CatalogUnavailable(loaded.error)
        }
        val settings = settingsRepository.settings(targetLocale)
        val result = practiceRepository.transact(targetLocale) { snapshot ->
            val nextSessionCount = snapshot.sessionCount + 1
            val cleared = snapshot.copy(activeBatch = null, sessionCount = nextSessionCount)
            composeNextBatchInto(composeNextBatch, cleared, catalog, settings, nextSessionCount)
        }
        if (result is ActiveBatchResult.Created) {
            settingsRepository.recordAppliedSettings(targetLocale, AppliedSettings(settings, sources))
        }
        return result
    }
}
