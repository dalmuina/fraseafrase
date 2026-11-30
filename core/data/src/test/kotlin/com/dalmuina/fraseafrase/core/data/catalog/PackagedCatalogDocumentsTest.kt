package com.dalmuina.fraseafrase.core.data.catalog

import io.kotest.matchers.collections.shouldContainExactly
import org.junit.jupiter.api.Test

class PackagedCatalogDocumentsTest {

    private fun registry(vararg ids: String) = ids.joinToString(prefix = "[", postfix = "]") { id ->
        """{ "id": "$id", "blocks": ["1000"], "productId": "$id", "nameKey": "n", "descriptionKey": "d" }"""
    }

    /** In-memory assets: [files] maps each full path to its text. */
    private fun load(vararg files: Pair<String, String>): List<CatalogDocument> {
        val assets = files.toMap()
        return PackagedCatalogDocuments(
            list = { dir ->
                assets.keys.filter { it.startsWith("$dir/") }
                    .map { it.removePrefix("$dir/").substringBefore('/') }
                    .distinct()
            },
            read = assets::get,
        ).load()
    }

    private fun base(text: String) = CatalogDocument(catalogSource = "base", catalogSourceOrder = 0, text = text)

    @Test
    fun `given base documents and a registry when loading then only phrase documents are the base`() {
        // Given / When
        val documents = load(
            "catalog/phrases-es-ES.json" to "es",
            "catalog/phrases-pt-PT.json" to "pt",
            "catalog/packs.json" to registry(),
            "catalog/notes.json" to "other",
            "catalog/phrases-it-IT.txt" to "other",
        )

        // Then
        documents.shouldContainExactly(base("es"), base("pt"))
    }

    @Test
    fun `given main and debug registries when loading then pack documents carry their id and order`() {
        // Given / When
        val documents = load(
            "catalog/phrases-pt-PT.json" to "base-pt",
            "catalog/packs.json" to registry("p1", "p2"),
            "catalog/packs-debug.json" to registry("dbg"),
            "catalog/packs/dbg/phrases-pt-PT.json" to "dbg-pt",
            "catalog/packs/p2/phrases-pt-PT.json" to "p2-pt",
            "catalog/packs/p1/phrases-es-ES.json" to "p1-es",
            "catalog/packs/p1/phrases-pt-PT.json" to "p1-pt",
            "catalog/packs/p1/notes.json" to "other",
        )

        // Then
        documents.shouldContainExactly(
            base("base-pt"),
            CatalogDocument("p1", 1, "p1-es"),
            CatalogDocument("p1", 1, "p1-pt"),
            CatalogDocument("p2", 2, "p2-pt"),
            CatalogDocument("dbg", 3, "dbg-pt"),
        )
    }

    @Test
    fun `given an unregistered pack directory when loading then it is ignored`() {
        // Given / When
        val documents = load(
            "catalog/packs.json" to registry("p1"),
            "catalog/packs/p1/phrases-pt-PT.json" to "p1-pt",
            "catalog/packs/stray/phrases-pt-PT.json" to "stray-pt",
        )

        // Then
        documents.shouldContainExactly(CatalogDocument("p1", 1, "p1-pt"))
    }

    @Test
    fun `given no debug registry when loading then only the main registry counts`() {
        // Given / When
        val documents = load(
            "catalog/phrases-pt-PT.json" to "base-pt",
            "catalog/packs.json" to registry("p1"),
            "catalog/packs/p1/phrases-pt-PT.json" to "p1-pt",
            "catalog/packs/dbg/phrases-pt-PT.json" to "dbg-pt",
        )

        // Then
        documents.shouldContainExactly(base("base-pt"), CatalogDocument("p1", 1, "p1-pt"))
    }

    // Scenario: Un registro malformado no impide cargar la base (spec: phrase-catalog), reading side
    @Test
    fun `given a malformed registry when loading then only the base documents are returned`() {
        // Given / When
        val documents = load(
            "catalog/phrases-es-ES.json" to "es",
            "catalog/phrases-pt-PT.json" to "pt",
            "catalog/packs.json" to "[{ not json",
            "catalog/packs/p1/phrases-pt-PT.json" to "p1-pt",
        )

        // Then
        documents.shouldContainExactly(base("es"), base("pt"))
    }
}
