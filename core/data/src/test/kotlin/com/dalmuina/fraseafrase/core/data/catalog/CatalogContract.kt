package com.dalmuina.fraseafrase.core.data.catalog

data class IdMismatch(val missing: List<String>, val extra: List<String>)

data class IdViolation(val id: String, val reason: IdViolationReason)

enum class IdViolationReason { MALFORMED, UNKNOWN_BLOCK, UNKNOWN_TOPIC }

data class LocaleMismatch(val missing: List<String>, val extra: List<String>)

/** [subject] is a pack id, a block or a product id depending on [reason]; [related] holds the other party, if any. */
data class RegistryViolation(
    val subject: String,
    val reason: RegistryViolationReason,
    val related: List<String> = emptyList(),
)

enum class RegistryViolationReason { UNKNOWN_BLOCK, SHARED_BLOCK, BASE_BLOCK, DUPLICATE_PACK_ID, DUPLICATE_PRODUCT_ID }

/**
 * Reglas de los ids del catálogo. Permanencia (ADR-0013): un id publicado no se retira ni cambia de posición, y las
 * frases nuevas van al final. Formato (ADR-0029): `<bloque>-<nivel>-<tema>-<nnn>`, con el bloque y el tema registrados.
 * Son comprobaciones de CI, no código de producción.
 */
object CatalogContract {

    private const val BASE_BLOCK = "0000"

    private val idFormat = Regex("^([0-9]{4})-(a1|a2|b1|b2|c1)-([a-z]+(?:_[a-z]+)*)-(?!000)([0-9]{3})$")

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

    /** Violaciones del registro de paquetes: bloques sin registrar, de la base o compartidos, e ids repetidos. */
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

    /** Claves que aparecen en más de un paquete, a partir de pares (clave, id de paquete). */
    private fun repeated(keyToPack: List<Pair<String, String>>, reason: RegistryViolationReason) =
        keyToPack.groupBy({ it.first }, { it.second })
            .filterValues { it.size > 1 }
            .map { (key, packIds) -> RegistryViolation(key, reason, packIds) }

    /** Directorios de documentos de paquete cuyo id no está en el registro. */
    internal fun unregisteredPackDirs(dirs: Set<String>, packs: List<PackRegistryEntry>): List<String> =
        (dirs - packs.map { it.id }.toSet()).sorted()

    /** El parseo tolerante da una lista vacía; solo es legítima si el texto es realmente `[]`. */
    internal fun isUnreadableRegistry(text: String, parsed: List<PackRegistryEntry>): Boolean =
        parsed.isEmpty() && text.filterNot(Char::isWhitespace) != "[]"

    /** Ids de un documento cuyo bloque no pertenece a su fuente. */
    fun foreignBlockIds(ids: List<String>, allowedBlocks: Set<String>): List<String> =
        ids.filterNot { blockOf(it) in allowedBlocks }

    /** Idiomas que a cada paquete le faltan o le sobran respecto a los de la base. */
    fun packLocaleMismatches(
        baseLocales: Set<String>,
        packLocales: Map<String, Set<String>>,
    ): Map<String, LocaleMismatch> =
        packLocales.mapValues { (_, locales) ->
            LocaleMismatch(missing = (baseLocales - locales).sorted(), extra = (locales - baseLocales).sorted())
        }.filterValues { it.missing.isNotEmpty() || it.extra.isNotEmpty() }

    /** Paquetes del registro principal e ids de frases de publicación que usan un bloque de depuración. */
    internal fun debugBlockViolations(
        mainPacks: List<PackRegistryEntry>,
        ids: List<String>,
        debugBlocks: Set<String>,
    ): List<String> =
        mainPacks.filter { pack -> pack.blocks.any { it in debugBlocks } }.map { it.id } +
            ids.filter { blockOf(it) in debugBlocks }

    private fun blockOf(id: String) = id.substringBefore('-')

    /** Los ids publicados son el prefijo del catálogo actual, en el mismo orden. */
    fun keepsReleasedPrefix(released: List<String>, current: List<String>): Boolean =
        current.take(released.size) == released
}
