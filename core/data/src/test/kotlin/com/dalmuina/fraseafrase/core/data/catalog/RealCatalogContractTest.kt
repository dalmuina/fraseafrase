package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.io.File

// Contract over the real packaged catalog (ADR-0013, ADR-0019, ADR-0029, ADR-0033), run per (source, language): the
// id permanence of one is independent of any other. `src/main/assets` is the release catalog because it does not
// include `src/debug/assets`. The debug catalog is a superset of it, so the per-document contracts run on that one and
// the whole-tree contracts run on both.
internal class RealCatalogContractTest {

    private companion object {
        val PACKAGED_LOCALES = setOf("pt-PT", "es-ES", "it-IT", "en-GB", "de-DE", "fr-FR", "ru-RU")

        const val DEBUG_PACK = "debug"

        val tree = CatalogTree.load(File("src/main/assets"))

        val debugTree = CatalogTree.loadDebug(File("src/main/assets"), File("src/debug/assets"))

        @JvmStatic
        fun packagedDocuments(): List<Arguments> = debugTree.documents.map { Arguments.of(it.source, it.locale) }

        @JvmStatic
        fun catalogTrees(): List<Arguments> =
            listOf(Arguments.of(named("release", tree)), Arguments.of(named("debug", debugTree)))

        @JvmStatic
        fun catalogTreesWithResources(): List<Arguments> = listOf(
            Arguments.of(named("release", tree), listOf(File("src/main/res"))),
            Arguments.of(named("debug", debugTree), listOf(File("src/main/res"), File("src/debug/res"))),
        )
    }

    // The debug build merges the main resources with its own
    private fun stringNamesByLocale(resDirs: List<File>): Map<String, Set<String>> =
        resDirs.map(PackTextResources::read).reduce { merged, next ->
            merged.mapValues { (locale, names) -> names + next.getValue(locale) }
        }

    private fun documentOf(source: String, locale: String) =
        debugTree.documentsOf(source).single { it.locale == locale }

    private fun allIds() = tree.documents.flatMap { it.ids() }.distinct()

    private fun registryLinesOf(name: String) =
        File("src/test/resources/catalog/$name.txt").readLines().filter(String::isNotBlank)

    private fun blockRegistry() = BlockRegistry.parse(registryLinesOf("blocks"))

    private fun topics() = registryLinesOf("topics").toSet()

    // Guards the parameterized cases: a missing base document would otherwise just drop its cases
    @Test
    fun `given the packaged base when listing its locales then every packaged locale has a document`() {
        tree.localesOf(BASE_CATALOG_SOURCE) shouldBe PACKAGED_LOCALES
    }

    // Scenario: Versión del esquema (spec: phrase-catalog) — each packaged document loads on its own
    @ParameterizedTest
    @MethodSource("packagedDocuments")
    fun `given a packaged document when parsing then it is loaded`(source: String, locale: String) {
        // When
        val result = CatalogJson.parsePhrases(documentOf(source, locale).text)

        // Then
        result.shouldBeInstanceOf<CatalogParseResult.PhrasesParsed>()
    }

    // Requirement: Un documento de cada paquete por cada idioma de la base (spec: phrase-catalog)
    // Contracts take the locale from the file name and seeding takes it from the header: both must agree
    @ParameterizedTest
    @MethodSource("packagedDocuments")
    fun `given a packaged document when reading its header then the target locale matches the file name`(
        source: String,
        locale: String,
    ) {
        // When
        val header = CatalogJson.headerOf(documentOf(source, locale).text)

        // Then
        header?.targetLocale shouldBe locale
    }

    // Scenario: Los documentos empaquetados cumplen el formato (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("packagedDocuments")
    fun `given the packaged ids of a document when checking their format then none violates it`(
        source: String,
        locale: String,
    ) {
        // Given
        val ids = documentOf(source, locale).ids()

        // When
        val violations = CatalogContract.idFormatViolations(ids, blockRegistry().blocks, topics())

        // Then
        violations.shouldBeEmpty()
    }

    // Scenario: Las frases empaquetadas no publicadas coinciden con su id (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("packagedDocuments")
    fun `given the unreleased phrases of a document when checking birth labels then all match`(
        source: String,
        locale: String,
    ) {
        // Given
        val phrases = documentOf(source, locale).phrases()
        val released = releasedIdsOf(source, locale).toSet()

        // When
        val mismatches = CatalogContract.birthLabelMismatches(phrases, released)

        // Then
        mismatches.shouldBeEmpty()
    }

    // Scenario: Ids publicados siguen presentes y en el mismo orden (spec: phrase-catalog)
    // Scenario: Un idioma destino nuevo sin ids publicados no bloquea su primera carga (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("packagedDocuments")
    fun `given the released ids of a document when checking it then the prefix is kept`(
        source: String,
        locale: String,
    ) {
        // Given
        val currentIds = documentOf(source, locale).ids()
        val releasedIds = releasedIdsOf(source, locale)

        // When / Then
        CatalogContract.retiredIds(releasedIds, currentIds).shouldBeEmpty()
        CatalogContract.keepsReleasedPrefix(releasedIds, currentIds) shouldBe true
    }

    // Scenario: Ids paralelos entre idiomas (spec: phrase-catalog) - per source
    // Scenario: El contrato se ejecuta sobre el catálogo de depuración (spec: phrase-catalog) - whole-tree contracts
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given all packaged documents when checking parallel ids per source then every language has the same ids`(
        tree: CatalogTree,
    ) {
        // Given
        val idsBySource = tree.sources.associateWith { source ->
            tree.documentsOf(source).associate { it.locale to it.ids() }
        }

        // When
        val mismatches = idsBySource.mapValues { (_, docs) -> CatalogContract.parallelIdMismatches(docs) }

        // Then
        mismatches.filterValues { it.isNotEmpty() }.shouldBeEmpty()
    }

    // Scenario: El catálogo empaquetado no contiene documentos de traducción (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged catalog assets when checking their roots then none has a source locale`(
        tree: CatalogTree,
    ) {
        // When
        val withSourceLocale = tree.documents.filter { "\"sourceLocale\"" in it.text }.map { it.source to it.locale }

        // Then
        tree.documents.isNotEmpty() shouldBe true
        withSourceLocale.shouldBeEmpty()
    }

    // Scenario: El catálogo empaquetado solo tiene portugués europeo (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged catalog when listing target locales then each source only has pt-PT portuguese`(
        tree: CatalogTree,
    ) {
        // When
        val portuguese = tree.sources.associateWith { source ->
            tree.localesOf(source).filter { it.startsWith("pt") }
        }

        // Then
        portuguese shouldBe tree.sources.associateWith { listOf("pt-PT") }
    }

    // Scenario: Los catálogos empaquetados cumplen el contrato de textos únicos (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged documents when checking unique texts per language then there are no violations`(
        tree: CatalogTree,
    ) {
        // When
        val violations = CatalogContract.duplicateTextViolations(tree.documents)

        // Then
        violations.shouldBeEmpty()
    }

    // Requirement: Revisión igual en todos los idiomas de una fuente (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged documents when checking revisions per source then every language has the same one`(
        tree: CatalogTree,
    ) {
        // When
        val mismatches = CatalogContract.revisionMismatches(tree.documents)

        // Then
        mismatches.shouldBeEmpty()
    }

    // Scenario: Los documentos rusos empaquetados tienen transliteración (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the russian documents when checking romanization then every phrase declares it`(
        tree: CatalogTree,
    ) {
        // Given
        val russian = tree.documents.filter { it.locale == "ru-RU" }

        // When
        val missing = russian.associate { document ->
            document.source to document.phrases().count { it.romanization == null }
        }

        // Then
        russian.isNotEmpty() shouldBe true
        missing shouldBe russian.associate { it.source to 0 }
    }

    // Requirement: Transliteración en todas las frases de un documento o en ninguna (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged documents when checking romanization presence then there are no violations`(
        tree: CatalogTree,
    ) {
        // When
        val violations = CatalogContract.romanizationPresenceViolations(tree.documents)

        // Then
        violations.shouldBeEmpty()
    }

    // Requirement: La transliteración solo usa alfabeto latino (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged documents when checking romanization characters then there are no violations`(
        tree: CatalogTree,
    ) {
        // When
        val violations = CatalogContract.romanizationScriptViolations(tree.documents)

        // Then
        violations.shouldBeEmpty()
    }

    // Scenario: El registro de publicación contiene el paquete Viajes (spec: phrase-catalog)
    // Scenario: El registro de publicación contiene los cinco paquetes en orden (spec: phrase-catalog)
    @Test
    fun `given the release registry when reading it then it has the published packs in order`() {
        tree.packs.map { Triple(it.id, it.blocks, it.productId) } shouldBe
            listOf(
                Triple("travel", listOf("1000"), "pack_travel"),
                Triple("business", listOf("2000"), "pack_business"),
                Triple("communication", listOf("3000"), "pack_communication"),
                Triple("entertainment", listOf("4000"), "pack_entertainment"),
                Triple("food", listOf("5000"), "pack_food"),
            )
    }

    // Scenario: El registro empaquetado cumple el contrato (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged registry when checking its contract then there are no violations`(
        tree: CatalogTree,
    ) {
        CatalogContract.isUnreadableRegistry(tree.registryText, tree.packs) shouldBe false
        CatalogContract.registryViolations(tree.packs, blockRegistry().blocks).shouldBeEmpty()
        CatalogContract.unregisteredPackDirs(tree.packDirs, tree.packs).shouldBeEmpty()
    }

    // Scenario: El registro de publicación cumple el contrato (spec: phrase-catalog)
    // Scenario: El registro de depuración cumple el contrato (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged registry when checking its samples then there are no violations`(
        tree: CatalogTree,
    ) {
        // When
        val violations = CatalogContract.sampleViolations(tree.packs, tree.documents)

        // Then
        violations.shouldBeEmpty()
    }

    // Scenario: El registro de publicación cumple el contrato (spec: phrase-catalog)
    // Scenario: El registro de depuración cumple el contrato (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTreesWithResources")
    fun `given the packaged registry when checking its text keys then there are no violations`(
        tree: CatalogTree,
        resDirs: List<File>,
    ) {
        // When
        val violations = CatalogContract.textKeyViolations(tree.packs, stringNamesByLocale(resDirs))

        // Then
        violations.shouldBeEmpty()
    }

    // Scenario: El registro de depuración cumple el contrato (spec: phrase-catalog)
    @Test
    fun `given the debug registry when reading the debug pack then it has 10 samples`() {
        // When
        val debugPack = debugTree.packs.single { it.id == DEBUG_PACK }

        // Then
        debugPack.sampleIds shouldHaveSize 10
    }

    // Scenario: Los documentos empaquetados contienen solo bloques de su fuente (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("packagedDocuments")
    fun `given a packaged document when checking its blocks then none is foreign to its source`(
        source: String,
        locale: String,
    ) {
        // Given
        val ids = documentOf(source, locale).ids()

        // When
        val foreign = CatalogContract.foreignBlockIds(ids, debugTree.allowedBlocks(source))

        // Then
        foreign.shouldBeEmpty()
    }

    // Requirement: Un documento de cada paquete por cada idioma de la base (spec: phrase-catalog)
    @ParameterizedTest
    @MethodSource("catalogTrees")
    fun `given the packaged packs when checking their locales then they match the base ones`(
        tree: CatalogTree,
    ) {
        // When
        val mismatches = CatalogContract.packLocaleMismatches(
            tree.localesOf(BASE_CATALOG_SOURCE),
            tree.packLocales(),
        )

        // Then
        mismatches.shouldBeEmpty()
    }

    // Scenario: El registro de bloques reserva 9000 para depuración (spec: phrase-catalog)
    @Test
    fun `given the block registry file when parsing it then 9000 is a debug block`() {
        // When
        val debugBlocks = blockRegistry().debugBlocks

        // Then
        debugBlocks shouldContain "9000"
    }

    // Design D8: no packaged registry entry nor phrase uses a debug block
    @Test
    fun `given the packaged catalog when checking debug blocks then none is used`() {
        // When
        val violations = CatalogContract.debugBlockViolations(tree.packs, allIds(), blockRegistry().debugBlocks)

        // Then
        violations.shouldBeEmpty()
    }

    // Scenario: El catálogo de depuración incluye el paquete debug (spec: phrase-catalog)
    @Test
    fun `given the debug assets when loading the registry then it has the debug pack with block 9000`() {
        // When
        val debugPack = debugTree.packs.singleOrNull { it.id == DEBUG_PACK }

        // Then
        debugPack?.blocks shouldBe listOf("9000")
    }

    // Scenario: Cada documento del paquete debug tiene 5 frases por nivel CEFR (spec: phrase-catalog)
    @Test
    fun `given the debug pack documents when counting by level then each base language has 5 per level A1 to C1`() {
        // Given
        val fivePerLevel = listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2, CefrLevel.C1)
            .associateWith { 5 }

        // When
        val countsByLocale = debugTree.documentsOf(DEBUG_PACK).associate { document ->
            document.locale to document.phrases().groupingBy { it.level }.eachCount()
        }

        // Then
        countsByLocale shouldBe tree.localesOf(BASE_CATALOG_SOURCE).associateWith { fivePerLevel }
    }

    // Scenario: La build de publicación no incluye el paquete debug (spec: phrase-catalog)
    @Test
    fun `given the release assets when loading the registry then it has no debug pack`() {
        // When
        val packIds = tree.packs.map { it.id }

        // Then
        packIds shouldNotContain DEBUG_PACK
        tree.packDirs shouldNotContain DEBUG_PACK
    }
}
