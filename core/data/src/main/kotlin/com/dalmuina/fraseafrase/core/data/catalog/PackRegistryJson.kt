package com.dalmuina.fraseafrase.core.data.catalog

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Entry of the phrase pack registry. */
@Serializable
internal data class PackRegistryEntry(
    val id: String,
    val blocks: List<String>,
    val productId: String,
    val nameKey: String,
    val descriptionKey: String,
    val sampleIds: List<String> = emptyList(),
)

/**
 * Pure parsing of the phrase pack registry. It is tolerant on purpose: an unreadable registry, or one with any
 * incomplete entry, counts as empty so the base catalog still loads. The registry contract test gives the diagnosis.
 */
internal object PackRegistryJson {

    fun parse(text: String): List<PackRegistryEntry> {
        val entries = runCatching { Json.decodeFromString<List<PackRegistryEntry>>(text) }.getOrDefault(emptyList())
        return entries.takeIf { list -> list.all(::isComplete) }.orEmpty()
    }

    /** Main registry entries followed by the debug ones. A missing text counts as an empty registry. */
    fun merge(main: String?, debug: String?): List<PackRegistryEntry> =
        listOfNotNull(main, debug).flatMap(::parse)

    /** Registry packaged in the assets; [read] returns the text of an asset, or `null` if it is missing. */
    fun packaged(read: (path: String) -> String?): List<PackRegistryEntry> =
        merge(read("$CATALOG_DIR/packs.json"), read("$CATALOG_DIR/packs-debug.json"))

    private fun isComplete(entry: PackRegistryEntry): Boolean = with(entry) {
        blocks.isNotEmpty() && (blocks + id + productId + nameKey + descriptionKey).none(String::isBlank)
    }
}
