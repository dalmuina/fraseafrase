package com.dalmuina.fraseafrase.core.data.catalog

/** Text of a catalog document, with the source it belongs to and the place of that source in the catalog. */
internal data class CatalogDocument(
    val catalogSource: String,
    val catalogSourceOrder: Int,
    val text: String,
)

/**
 * Packaged catalog documents: the base ones followed by those of every registered pack, in registry order.
 * [list] returns the entry names of an assets directory and [read] the text of an asset, or `null` if it is missing.
 */
internal class PackagedCatalogDocuments(
    private val list: (dir: String) -> List<String>,
    private val read: (path: String) -> String?,
) {

    fun load(): List<CatalogDocument> {
        val packs = PackRegistryJson.merge(read("$CATALOG_DIR/packs.json"), read("$CATALOG_DIR/packs-debug.json"))
        return documentsIn(CATALOG_DIR, BASE_CATALOG_SOURCE, BASE_SOURCE_ORDER) +
            packs.flatMapIndexed { index, pack ->
                documentsIn("$CATALOG_DIR/packs/${pack.id}", pack.id, BASE_SOURCE_ORDER + index + 1)
            }
    }

    private fun documentsIn(dir: String, catalogSource: String, catalogSourceOrder: Int): List<CatalogDocument> =
        list(dir)
            .filter { it.startsWith("phrases-") && it.endsWith(".json") }
            .mapNotNull { name -> read("$dir/$name") }
            .map { text -> CatalogDocument(catalogSource, catalogSourceOrder, text) }

    private companion object {
        const val CATALOG_DIR = "catalog"
        const val BASE_SOURCE_ORDER = 0
    }
}
