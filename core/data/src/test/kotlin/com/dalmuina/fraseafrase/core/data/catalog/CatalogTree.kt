package com.dalmuina.fraseafrase.core.data.catalog

import java.io.File

/** A phrase document of the tree: the source it belongs to and the target locale taken from its file name. */
internal data class CatalogTreeDocument(val source: String, val locale: String, val text: String) {
    fun phrases(): List<TargetPhrase> = (CatalogJson.parsePhrases(text) as CatalogParseResult.PhrasesParsed).phrases

    fun ids(): List<String> = phrases().map { it.id.value }
}

/**
 * Catalog found under `catalog/` in an assets directory: base documents, main registry and the documents of every
 * registered pack. [packDirs] lists every directory of `catalog/packs/`, registered or not.
 */
internal data class CatalogTree(
    val registryText: String,
    val packs: List<PackRegistryEntry>,
    val packDirs: Set<String>,
    val documents: List<CatalogTreeDocument>,
) {
    /** The base followed by every registered pack, with or without documents. */
    val sources: List<String> get() = (listOf(BASE_CATALOG_SOURCE) + packs.map { it.id }).distinct()

    fun documentsOf(source: String): List<CatalogTreeDocument> = documents.filter { it.source == source }

    fun localesOf(source: String): Set<String> = documentsOf(source).map { it.locale }.toSet()

    /** Locales of every registered pack, with an empty set for the packs without documents. */
    fun packLocales(): Map<String, Set<String>> = packs.associate { it.id to localesOf(it.id) }

    fun allowedBlocks(source: String): Set<String> =
        if (source == BASE_CATALOG_SOURCE) {
            setOf(BASE_BLOCK)
        } else {
            packs.filter { it.id == source }.flatMap { it.blocks }.toSet()
        }

    companion object {
        fun load(assetsRoot: File): CatalogTree {
            val catalog = File(assetsRoot, "catalog")
            val registryText = File(catalog, "packs.json").readText()
            val packs = PackRegistryJson.parse(registryText)
            val packsDir = File(catalog, "packs")
            return CatalogTree(
                registryText = registryText,
                packs = packs,
                packDirs = dirNamesIn(packsDir),
                documents = documentsIn(catalog, BASE_CATALOG_SOURCE) + packDocumentsIn(packsDir, packs),
            )
        }

        /**
         * Catalog of the debug build (design D9): the one of [mainAssetsRoot] plus the debug registry and its pack
         * documents. [registryText] is the debug registry, as the main one is already checked on the release tree.
         */
        fun loadDebug(mainAssetsRoot: File, debugAssetsRoot: File): CatalogTree {
            val main = load(mainAssetsRoot)
            val catalog = File(debugAssetsRoot, "catalog")
            val registryText = File(catalog, "packs-debug.json").readText()
            val debugPacks = PackRegistryJson.parse(registryText)
            val packsDir = File(catalog, "packs")
            return CatalogTree(
                registryText = registryText,
                packs = main.packs + debugPacks,
                packDirs = main.packDirs + dirNamesIn(packsDir),
                documents = main.documents + packDocumentsIn(packsDir, debugPacks),
            )
        }

        private fun dirNamesIn(dir: File): Set<String> =
            dir.listFiles { file -> file.isDirectory }.orEmpty().map { it.name }.toSet()

        private fun packDocumentsIn(packsDir: File, packs: List<PackRegistryEntry>): List<CatalogTreeDocument> =
            packs.map { it.id }.distinct().flatMap { documentsIn(File(packsDir, it), it) }

        private fun documentsIn(dir: File, source: String): List<CatalogTreeDocument> =
            dir.listFiles { file -> file.name.startsWith("phrases-") && file.extension == "json" }
                .orEmpty()
                .sortedBy { it.name }
                .map { CatalogTreeDocument(source, it.nameWithoutExtension.removePrefix("phrases-"), it.readText()) }
    }
}

/**
 * Released ids of a (source, locale). The base files must exist; a pack without a file has not released any id yet.
 */
internal fun releasedIdsOf(source: String, locale: String): List<String> {
    val isBase = source == BASE_CATALOG_SOURCE
    val dir = if (isBase) "src/test/resources/catalog" else "src/test/resources/catalog/packs/$source"
    val file = File(dir, "released-ids-$locale.txt")
    return if (!isBase && !file.exists()) emptyList() else file.readLines().filter(String::isNotBlank)
}
