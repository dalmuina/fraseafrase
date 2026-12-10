package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import java.text.Normalizer
import java.util.Locale

/** The only block the base catalog may use. */
internal const val BASE_BLOCK = "0000"

data class IdMismatch(val missing: List<String>, val extra: List<String>)

data class IdViolation(val id: String, val reason: IdViolationReason)

enum class IdViolationReason { MALFORMED, UNKNOWN_BLOCK, UNKNOWN_TOPIC }

data class LocaleMismatch(val missing: List<String>, val extra: List<String>)

/** A phrase id of a source whose documents declare different revisions; [revisions] maps each locale to its one. */
data class RevisionMismatch(val source: String, val id: String, val revisions: Map<String, Int>)

/** [subject] is a pack id, a block or a product id depending on [reason]; [related] holds the other party, if any. */
data class RegistryViolation(
    val subject: String,
    val reason: RegistryViolationReason,
    val related: List<String> = emptyList(),
)

enum class RegistryViolationReason { UNKNOWN_BLOCK, SHARED_BLOCK, BASE_BLOCK, DUPLICATE_PACK_ID, DUPLICATE_PRODUCT_ID }

private const val SAMPLES_PER_LEVEL = 2

/** [sampleId], [level] with its [count] and [locale] are filled in depending on [reason]. */
data class SampleViolation(
    val packId: String,
    val reason: SampleViolationReason,
    val sampleId: String? = null,
    val level: CefrLevel? = null,
    val count: Int? = null,
    val locale: String? = null,
)

enum class SampleViolationReason { LEVEL_COUNT, FOREIGN_BLOCK, MISSING_IN_LOCALE, DUPLICATE }

/** A text key of a pack that [locale] does not declare. */
data class TextKeyViolation(val packId: String, val key: String, val locale: String)

/** Ids of the phrases of [locale] that share the normalized [text], in order of appearance. */
data class DuplicateTextViolation(val locale: String, val text: String, val ids: List<String>)

/** Ids without romanization in a document of [source] and [locale] where other phrases declare it. */
data class RomanizationPresenceViolation(val source: String, val locale: String, val ids: List<String>)

/** [character] is the first one of the romanization of [id] that is not allowed. */
data class RomanizationScriptViolation(val source: String, val locale: String, val id: String, val character: Char)

/**
 * Reglas de los ids del catálogo. Permanencia (ADR-0013): un id publicado no se retira ni cambia de posición, y las
 * frases nuevas van al final. Formato (ADR-0029): `<bloque>-<nivel>-<tema>-<nnn>`, con el bloque y el tema registrados.
 * Son comprobaciones de CI, no código de producción.
 */
object CatalogContract {

    private val idFormat = Regex("^([0-9]{4})-(a1|a2|b1|b2|c1)-([a-z]+(?:_[a-z]+)*)-(?!000)([0-9]{3})$")
    private val punctuation = Regex("\\p{P}")

    /** Explicit ranges: `isDigit` and `isWhitespace` would also admit non ASCII digits and spaces. */
    private val romanizationCharacter = Regex("[A-Za-z0-9 \\p{P}]")

    /** `\p{Z}` adds the no-break space, which `\s` does not match. */
    private val spaces = Regex("[\\s\\p{Z}]+")

    /** Ids que no cumplen el formato o usan un bloque o un tema sin registrar, con el primer motivo encontrado. */
    fun idFormatViolations(ids: List<String>, blocks: Set<String>, topics: Set<String>): List<IdViolation> =
        ids.mapNotNull { id ->
            val parts = idFormat.matchEntire(id)?.groupValues
            val reason = when {
                parts == null -> IdViolationReason.MALFORMED
                parts[1] !in blocks -> IdViolationReason.UNKNOWN_BLOCK
                parts[3] !in topics -> IdViolationReason.UNKNOWN_TOPIC
                else -> null
            }
            reason?.let { IdViolation(id, it) }
        }

    /**
     * Ids no publicados cuyo nivel o tema no coinciden con los de la frase. Las publicadas pueden reclasificarse sin
     * cambiar de id, y los ids mal formados ya los detecta [idFormatViolations].
     */
    fun birthLabelMismatches(phrases: List<TargetPhrase>, released: Set<String>): List<String> =
        phrases.filter { phrase ->
            val parts = idFormat.matchEntire(phrase.id.value)?.groupValues
            phrase.id.value !in released &&
                parts != null &&
                (parts[2] != phrase.level.name.lowercase() || parts[3] != phrase.topic.value)
        }.map { it.id.value }

    /** Ids publicados que ya no aparecen en el catálogo actual. Una lista no vacía rompe la regla. */
    fun retiredIds(released: List<String>, current: List<String>): List<String> {
        val currentIds = current.toSet()
        return released.filterNot { it in currentIds }
    }

    /**
     * Ids paralelos entre idiomas: todos los documentos deben tener el mismo conjunto de ids. Por cada idioma que no
     * lo cumple devuelve los ids que le faltan respecto a la unión de todos y los que solo él tiene (ningún otro
     * documento los contiene). Un mapa vacío significa que el contrato se cumple.
     */
    fun parallelIdMismatches(docs: Map<String, List<String>>): Map<String, IdMismatch> {
        val union = docs.values.flatten().toSet()
        return docs.mapNotNull { (locale, ids) ->
            val own = ids.toSet()
            val others = docs.filterKeys { it != locale }.values.flatten().toSet()
            val mismatch = IdMismatch(
                missing = union.filterNot { it in own },
                extra = ids.filterNot { it in others }.distinct(),
            )
            if (mismatch.missing.isEmpty() && mismatch.extra.isEmpty()) null else locale to mismatch
        }.toMap()
    }

    /** Pack registry violations: unregistered, base or shared blocks, and repeated ids. */
    internal fun registryViolations(packs: List<PackRegistryEntry>, blocks: Set<String>): List<RegistryViolation> {
        val blockViolations = packs.flatMap { pack ->
            pack.blocks.mapNotNull { block ->
                when {
                    block == BASE_BLOCK -> RegistryViolation(pack.id, RegistryViolationReason.BASE_BLOCK)
                    block !in blocks ->
                        RegistryViolation(pack.id, RegistryViolationReason.UNKNOWN_BLOCK, listOf(block))
                    else -> null
                }
            }
        }
        val packBlocks = packs.flatMap { pack -> pack.blocks.distinct().map { it to pack.id } }
        return blockViolations +
            repeated(packBlocks, RegistryViolationReason.SHARED_BLOCK) +
            packs.groupBy { it.id }.filterValues { it.size > 1 }.keys
                .map { RegistryViolation(it, RegistryViolationReason.DUPLICATE_PACK_ID) } +
            repeated(packs.map { it.productId to it.id }, RegistryViolationReason.DUPLICATE_PRODUCT_ID)
    }

    /** Keys that appear in more than one pack, from (key, pack id) pairs. */
    private fun repeated(keyToPack: List<Pair<String, String>>, reason: RegistryViolationReason) =
        keyToPack.groupBy({ it.first }, { it.second })
            .filterValues { it.size > 1 }
            .map { (key, packIds) -> RegistryViolation(key, reason, packIds) }

    /** Pack document directories whose id is not in the registry. */
    internal fun unregisteredPackDirs(dirs: Set<String>, packs: List<PackRegistryEntry>): List<String> =
        (dirs - packs.map { it.id }.toSet()).sorted()

    /** Tolerant parsing yields an empty list; it is only legitimate if the text really is `[]`. */
    internal fun isUnreadableRegistry(text: String, parsed: List<PackRegistryEntry>): Boolean =
        parsed.isEmpty() && text.filterNot(Char::isWhitespace) != "[]"

    /** Ids of a document whose block does not belong to its source. */
    fun foreignBlockIds(ids: List<String>, allowedBlocks: Set<String>): List<String> =
        ids.filterNot { blockOf(it) in allowedBlocks }

    /** Languages each pack lacks or has in excess compared with the base ones. */
    fun packLocaleMismatches(
        baseLocales: Set<String>,
        packLocales: Map<String, Set<String>>,
    ): Map<String, LocaleMismatch> =
        packLocales.mapValues { (_, locales) ->
            LocaleMismatch(missing = (baseLocales - locales).sorted(), extra = (locales - baseLocales).sorted())
        }.filterValues { it.missing.isNotEmpty() || it.extra.isNotEmpty() }

    /** Main registry packs and release phrase ids that use a debug block. */
    internal fun debugBlockViolations(
        mainPacks: List<PackRegistryEntry>,
        ids: List<String>,
        debugBlocks: Set<String>,
    ): List<String> =
        mainPacks.filter { pack -> pack.blocks.any { it in debugBlocks } }.map { it.id } +
            ids.filter { blockOf(it) in debugBlocks }

    /**
     * Samples of each pack that are repeated, belong to another block or are missing in one of its locales, and levels
     * without exactly two samples. The level is the one the phrase has in each document, not the one in its id.
     */
    internal fun sampleViolations(
        packs: List<PackRegistryEntry>,
        documents: List<CatalogTreeDocument>,
    ): List<SampleViolation> = packs.flatMap { pack ->
        val levelsByLocale = documents.filter { it.source == pack.id }
            .associate { doc -> doc.locale to doc.phrases().associate { it.id.value to it.level } }
        val samples = pack.sampleIds.distinct()
        val duplicates = pack.sampleIds.groupBy { it }.filterValues { it.size > 1 }.keys
            .map { SampleViolation(pack.id, SampleViolationReason.DUPLICATE, sampleId = it) }
        val foreign = foreignBlockIds(samples, pack.blocks.toSet())
            .map { SampleViolation(pack.id, SampleViolationReason.FOREIGN_BLOCK, sampleId = it) }
        val missing = levelsByLocale.flatMap { (locale, levels) ->
            samples.filterNot { it in levels }.map {
                SampleViolation(pack.id, SampleViolationReason.MISSING_IN_LOCALE, sampleId = it, locale = locale)
            }
        }
        // A pack without documents still has to be reported: it is checked as a single locale with no phrases.
        val levels = levelsByLocale.values.ifEmpty { listOf(emptyMap()) }
        duplicates + foreign + missing + levelCountViolations(pack.id, samples, levels)
    }

    /** A sample absent from a locale keeps the level of the others there, as its absence is reported on its own. */
    private fun levelCountViolations(
        packId: String,
        samples: List<String>,
        levelsByLocale: Collection<Map<String, CefrLevel>>,
    ): List<SampleViolation> {
        val anyLevel = levelsByLocale.fold(emptyMap<String, CefrLevel>()) { all, levels -> all + levels }
        return levelsByLocale.flatMap { levels ->
            val counts = samples.mapNotNull { levels[it] ?: anyLevel[it] }.groupingBy { it }.eachCount()
            CefrLevel.entries.map { it to (counts[it] ?: 0) }
                .filter { (_, count) -> count != SAMPLES_PER_LEVEL }
                .map { (level, count) ->
                    SampleViolation(packId, SampleViolationReason.LEVEL_COUNT, level = level, count = count)
                }
        }.distinct()
    }

    /** Name and description keys of each pack missing from any of the locales of [stringsByLocale]. */
    internal fun textKeyViolations(
        packs: List<PackRegistryEntry>,
        stringsByLocale: Map<String, Set<String>>,
    ): List<TextKeyViolation> = packs.flatMap { pack ->
        stringsByLocale.flatMap { (locale, names) ->
            listOf(pack.nameKey, pack.descriptionKey)
                .filterNot { it in names }
                .map { TextKeyViolation(pack.id, it, locale) }
        }
    }

    /** Ids that do not have the same revision in every document of their source. */
    internal fun revisionMismatches(documents: List<CatalogTreeDocument>): List<RevisionMismatch> =
        documents.groupBy { it.source }.flatMap { (source, sourceDocuments) ->
            sourceDocuments.flatMap { document -> document.phrases().map { document.locale to it } }
                .groupBy { (_, phrase) -> phrase.id.value }
                .map { (id, entries) ->
                    RevisionMismatch(source, id, entries.associate { (locale, phrase) -> locale to phrase.revision })
                }
                .filter { it.revisions.values.distinct().size > 1 }
        }

    /** Texts used by more than one phrase of the same language, across all sources. */
    internal fun duplicateTextViolations(documents: List<CatalogTreeDocument>): List<DuplicateTextViolation> =
        documents.groupBy { it.locale }.flatMap { (locale, localeDocuments) ->
            localeDocuments.flatMap { it.phrases() }
                .groupBy({ normalizedText(it.target) }, { it.id.value })
                .filterValues { it.size > 1 }
                .map { (text, ids) -> DuplicateTextViolation(locale, text, ids) }
        }

    /** NFC, lowercase, without punctuation and with single spaces. Diacritics are kept on purpose. */
    internal fun normalizedText(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
            .replace(punctuation, "")
            .replace(spaces, " ")
            .trim()

    /** Documents where only some phrases declare a romanization. */
    internal fun romanizationPresenceViolations(
        documents: List<CatalogTreeDocument>,
    ): List<RomanizationPresenceViolation> = documents.mapNotNull { document ->
        val (romanized, missing) = document.phrases().partition { it.romanization != null }
        if (romanized.isEmpty() || missing.isEmpty()) {
            null
        } else {
            RomanizationPresenceViolation(document.source, document.locale, missing.map { it.id.value })
        }
    }

    /** First character of each romanization that is not an ASCII letter or digit, a space or punctuation. */
    internal fun romanizationScriptViolations(
        documents: List<CatalogTreeDocument>,
    ): List<RomanizationScriptViolation> = documents.flatMap { document ->
        document.phrases().mapNotNull { phrase ->
            phrase.romanization?.firstOrNull { !romanizationCharacter.matches(it.toString()) }
                ?.let { RomanizationScriptViolation(document.source, document.locale, phrase.id.value, it) }
        }
    }

    private fun blockOf(id: String) = id.substringBefore('-')

    /** Los ids publicados son el prefijo del catálogo actual, en el mismo orden. */
    fun keepsReleasedPrefix(released: List<String>, current: List<String>): Boolean =
        current.take(released.size) == released
}
