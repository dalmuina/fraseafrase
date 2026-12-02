package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogPhrase
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainCatalogPhrasesForActiveLanguage
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PracticeBatch
import javax.inject.Inject

/**
 * Lee la sesión de práctica: la tanda activa con el texto de cada frase (ADR-0012). Compone la tanda si no existe,
 * a través de [ObtainActiveBatch], y une cada entrada con su frase del catálogo por id, en el orden de la tanda.
 */
class ObtainPracticeSession @Inject constructor(
    private val obtainActiveBatch: ObtainActiveBatch,
    private val obtainCatalogPhrases: ObtainCatalogPhrasesForActiveLanguage,
    private val practiceRepository: PracticeRepository,
) {

    suspend operator fun invoke(targetLocale: LanguageTag): PracticeSessionResult =
        when (val active = obtainActiveBatch(targetLocale)) {
            is ActiveBatchResult.Existing -> withText(targetLocale, active.batch)
            is ActiveBatchResult.Created -> withText(targetLocale, active.batch)
            ActiveBatchResult.NothingAvailable -> PracticeSessionResult.NothingToPractice
            is ActiveBatchResult.CatalogUnavailable -> PracticeSessionResult.CatalogFailed(active.error)
        }

    private suspend fun withText(targetLocale: LanguageTag, batch: PracticeBatch): PracticeSessionResult =
        when (val loaded = obtainCatalogPhrases(targetLocale)) {
            is CatalogLoadResult.Loaded -> {
                val practiceItems = items(batch, loaded.phrases)
                if (practiceItems.isEmpty()) {
                    PracticeSessionResult.NothingToPractice
                } else {
                    PracticeSessionResult.Ready(
                        items = practiceItems,
                        isComplete = batch.entries.all { it.answeredInBatch },
                        batchOutcome = practiceRepository.read(targetLocale).batchOutcome,
                    )
                }
            }
            is CatalogLoadResult.Failed -> PracticeSessionResult.CatalogFailed(loaded.error)
        }

    private fun items(batch: PracticeBatch, phrases: List<CatalogPhrase>): List<PracticeItem> {
        val byId = phrases.associateBy { it.id }
        return batch.entries.map { entry ->
            val phrase = requireNotNull(byId[entry.id]) {
                "Phrase ${entry.id.value} is in the batch but not in the catalog"
            }
            PracticeItem(
                id = entry.id,
                source = phrase.source,
                target = phrase.target,
                targetLocale = phrase.targetLocale,
                cefrLevel = phrase.level,
                streak = entry.streak,
                level = entry.level,
                catalogSource = phrase.catalogSource,
                isNew = entry.answerHistory == null,
            )
        }
    }
}
