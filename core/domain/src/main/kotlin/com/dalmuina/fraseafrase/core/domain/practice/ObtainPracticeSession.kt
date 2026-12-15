package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogPhrase
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainCatalogPhrasesForActiveLanguage
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PracticeBatch
import javax.inject.Inject

/**
 * Lee la sesión de práctica: la tanda activa con el texto de cada frase (ADR-0012). Compone la tanda si no existe,
 * a través de [ObtainActiveBatch], y une cada entrada con su frase del catálogo por id, en el orden de la tanda.
 * Antes de mostrarlas, reinicia y persiste las entradas cuya frase ha sido sustituida en el catálogo. Rellena
 * [PracticeItem.packName] con el nombre del paquete según el registro, o con su id si no está registrado.
 */
class ObtainPracticeSession @Inject constructor(
    private val obtainActiveBatch: ObtainActiveBatch,
    private val obtainCatalogPhrases: ObtainCatalogPhrasesForActiveLanguage,
    private val practiceRepository: PracticeRepository,
    private val packRepository: PackRepository,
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
            is CatalogLoadResult.Loaded -> session(
                targetLocale,
                restartingReplaced(targetLocale, batch, loaded.phrases),
                loaded.phrases,
            )
            is CatalogLoadResult.Failed -> PracticeSessionResult.CatalogFailed(loaded.error)
        }

    private suspend fun session(
        targetLocale: LanguageTag,
        batch: PracticeBatch?,
        phrases: List<CatalogPhrase>,
    ): PracticeSessionResult {
        if (batch == null || batch.entries.isEmpty()) return PracticeSessionResult.NothingToPractice
        return PracticeSessionResult.Ready(
            items = items(batch, phrases),
            isComplete = batch.entries.all { it.answeredInBatch },
            batchOutcome = practiceRepository.read(targetLocale).batchOutcome,
        )
    }

    /** La tanda con las frases sustituidas reiniciadas; solo escribe si alguna entrada no es vigente. */
    private suspend fun restartingReplaced(
        targetLocale: LanguageTag,
        batch: PracticeBatch,
        phrases: List<CatalogPhrase>,
    ): PracticeBatch? {
        val revisions: Map<PhraseId, Int> = phrases.associate { it.id to it.revision }
        val isOutdated = batch.entries.any { it.isReplacedIn(revisions) }
        if (!isOutdated) return batch
        return practiceRepository.transact(targetLocale) { snapshot ->
            val next = snapshot.restartingReplaced(revisions)
            PracticeChange(next, next.batch())
        }
    }

    private suspend fun items(batch: PracticeBatch, phrases: List<CatalogPhrase>): List<PracticeItem> {
        val byId = phrases.associateBy { it.id }
        val packNames = packRepository.packs().associate { it.id to it.name }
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
                romanization = phrase.romanization,
                packName = (phrase.catalogSource as? PhraseSource.Pack)?.let { packNames[it.id] ?: it.id.value },
            )
        }
    }
}
