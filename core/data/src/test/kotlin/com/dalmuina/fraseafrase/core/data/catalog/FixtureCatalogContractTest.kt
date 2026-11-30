package com.dalmuina.fraseafrase.core.data.catalog

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.io.File

// Contracts over a sample catalog tree with a base and one pack, as main has no packs yet (design D8).
class FixtureCatalogContractTest {

    private val tree = CatalogTree.load(File("src/test/resources/catalog-fixture"))

    private fun registryLinesOf(name: String) =
        File("src/test/resources/catalog/$name.txt").readLines().filter(String::isNotBlank)

    private val blockRegistry = BlockRegistry.parse(registryLinesOf("blocks"))

    private fun idsOf(source: String, locale: String) =
        tree.documentsOf(source).single { it.locale == locale }.ids()

    // Design D8: the fixture tree has a base and the "fixture" pack, both in pt-PT and es-ES
    @Test
    fun `given the fixture tree when loading then it has the base and the pack documents`() {
        // When
        val documents = tree.documents.map { it.source to it.locale }

        // Then
        tree.sources shouldContainExactly listOf("base", "fixture")
        documents.toSet() shouldBe setOf(
            "base" to "pt-PT",
            "base" to "es-ES",
            "fixture" to "pt-PT",
            "fixture" to "es-ES",
        )
        tree.packDirs shouldBe setOf("fixture")
    }

    // Requirement: Un documento de cada paquete por cada idioma de la base (spec: phrase-catalog)
    @Test
    fun `given the fixture tree when reading headers then each target locale matches its file name`() {
        // When
        val headers = tree.documents.map { CatalogJson.headerOf(it.text)?.targetLocale }

        // Then
        tree.documents.size shouldBe 4
        headers shouldBe tree.documents.map { it.locale }
    }

    // Scenario: Ids paralelos entre idiomas (spec: phrase-catalog) - per source
    @Test
    fun `given the fixture tree when checking parallel ids per source then every language matches`() {
        // Given
        val idsBySource = tree.sources.associateWith { source ->
            tree.documentsOf(source).associate { it.locale to it.ids() }
        }

        // When
        val mismatches = idsBySource.mapValues { (_, docs) -> CatalogContract.parallelIdMismatches(docs) }

        // Then
        idsBySource.keys shouldBe setOf("base", "fixture")
        mismatches.filterValues { it.isNotEmpty() }.shouldBeEmpty()
    }

    // Scenario: Los documentos empaquetados cumplen el formato (spec: phrase-catalog)
    @Test
    fun `given the fixture tree when checking the id format then no id violates it`() {
        // Given
        val ids = tree.documents.flatMap { it.ids() }

        val topics = registryLinesOf("topics").toSet()

        // When
        val violations = CatalogContract.idFormatViolations(ids, blockRegistry.blocks, topics)

        // Then
        ids.size shouldBe 4
        violations.shouldBeEmpty()
    }

    // Scenario: Las frases empaquetadas no publicadas coinciden con su id (spec: phrase-catalog)
    @Test
    fun `given the fixture tree when checking birth labels then all match`() {
        // When
        val mismatches = tree.documents.flatMap {
            CatalogContract.birthLabelMismatches(it.phrases(), releasedIdsOf(it.source, it.locale).toSet())
        }

        // Then
        tree.documents.size shouldBe 4
        mismatches.shouldBeEmpty()
    }

    // Requirement: Portugués europeo como única variante de portugués (spec: phrase-catalog) - per source
    @Test
    fun `given the fixture tree when listing portuguese documents then each source has only pt-PT`() {
        // When
        val portuguese = tree.sources.associateWith { source ->
            tree.localesOf(source).filter { it.startsWith("pt") }
        }

        // Then
        portuguese shouldBe mapOf("base" to listOf("pt-PT"), "fixture" to listOf("pt-PT"))
    }

    // Requirement: Contrato del registro de paquetes (spec: phrase-catalog)
    @Test
    fun `given the fixture tree when checking its registry then there are no violations`() {
        // Then
        tree.packs.map { it.id } shouldContainExactly listOf("fixture")
        CatalogContract.isUnreadableRegistry(tree.registryText, tree.packs) shouldBe false
        CatalogContract.registryViolations(tree.packs, blockRegistry.blocks).shouldBeEmpty()
        CatalogContract.unregisteredPackDirs(tree.packDirs, tree.packs).shouldBeEmpty()
    }

    // Requirement: Cada documento contiene solo bloques de su fuente (spec: phrase-catalog)
    @Test
    fun `given the fixture tree when checking blocks per document then none has foreign ids`() {
        // When
        val foreign = tree.documents.flatMap {
            CatalogContract.foreignBlockIds(it.ids(), tree.allowedBlocks(it.source))
        }

        // Then
        tree.documents.size shouldBe 4
        tree.allowedBlocks("base") shouldBe setOf("0000")
        tree.allowedBlocks("fixture") shouldBe setOf("9000")
        foreign.shouldBeEmpty()
    }

    // Requirement: Un documento de cada paquete por cada idioma de la base (spec: phrase-catalog)
    @Test
    fun `given the fixture tree when checking pack locales then they match the base ones`() {
        // Given
        val packLocales = tree.packLocales()

        // When
        val mismatches = CatalogContract.packLocaleMismatches(tree.localesOf("base"), packLocales)

        // Then
        packLocales.keys shouldBe setOf("fixture")
        mismatches.shouldBeEmpty()
    }

    // Design D8: the debug block contract is checked in the failing direction
    @Test
    fun `given the fixture tree when checking debug blocks then it reports the pack and its phrase`() {
        // Given
        val ids = tree.documents.flatMap { it.ids() }.distinct()

        // When
        val violations = CatalogContract.debugBlockViolations(tree.packs, ids, blockRegistry.debugBlocks)

        // Then
        violations shouldContainExactly listOf("fixture", "9000-a1-saludos-001")
    }

    // Scenario: Un paquete sin ids publicados no bloquea su primera carga (spec: phrase-catalog)
    @Test
    fun `given a pack without a released ids file when checking its contract then it passes`() {
        // Given
        val current = idsOf("fixture", "pt-PT")

        // When
        val released = releasedIdsOf("fixture", "pt-PT")

        // Then
        released.shouldBeEmpty()
        CatalogContract.retiredIds(released, current).shouldBeEmpty()
        CatalogContract.keepsReleasedPrefix(released, current) shouldBe true
    }

    // Scenario: Retirar un id de un paquete no afecta al contrato de la base (spec: phrase-catalog)
    @Test
    fun `given a pack that retires a released id when checking each source then only the pack fails`() {
        // Given
        val released = mapOf(
            ("base" to "pt-PT") to listOf("0000-a1-saludos-001"),
            ("fixture" to "pt-PT") to listOf("9000-a1-saludos-001", "9000-a1-saludos-002"),
        )

        // When
        val retired = released.mapValues { (key, ids) ->
            CatalogContract.retiredIds(ids, idsOf(key.first, key.second))
        }

        // Then
        retired shouldBe mapOf(
            ("base" to "pt-PT") to emptyList(),
            ("fixture" to "pt-PT") to listOf("9000-a1-saludos-002"),
        )
    }
}
