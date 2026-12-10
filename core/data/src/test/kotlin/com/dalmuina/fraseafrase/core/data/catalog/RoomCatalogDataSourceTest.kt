package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.data.practice.PhraseProgressEntity
import com.dalmuina.fraseafrase.core.data.practice.inMemoryPracticeDatabase
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomCatalogDataSourceTest {

    private val ptPt = LanguageTag("pt-PT")
    private val esEs = LanguageTag("es-ES")
    private val itIt = LanguageTag("it-IT")

    private fun phraseDocument(
        targetLocale: String = "pt-PT",
        id: String = "0000-a1-saludos-001",
        target: String = "Bom dia",
    ) = """
        {
          "schemaVersion": 1,
          "targetLocale": "$targetLocale",
          "phrases": [
            { "id": "$id", "level": "A1", "topic": "saludos", "target": "$target" }
          ]
        }
    """.trimIndent()

    private fun twoPhraseDocument(targetLocale: String, first: String, second: String) = """
        {
          "schemaVersion": 1,
          "targetLocale": "$targetLocale",
          "phrases": [
            { "id": "0000-a1-saludos-001", "level": "A1", "topic": "saludos", "target": "$first" },
            { "id": "0000-a1-saludos-002", "level": "A1", "topic": "saludos", "target": "$second" }
          ]
        }
    """.trimIndent()

    private fun source(database: CatalogDatabase, documents: () -> List<String>) = RoomCatalogDataSource(
        database = database,
        catalogDocuments = { documents().map { CatalogDocument("base", 0, it) } },
        dispatcher = UnconfinedTestDispatcher(),
    )

    private fun threeLanguages() = listOf(
        phraseDocument(targetLocale = "pt-PT", target = "Bom dia"),
        phraseDocument(targetLocale = "it-IT", target = "Buongiorno"),
        phraseDocument(targetLocale = "es-ES", target = "Buenos días"),
    )

    private fun sourceOf(database: CatalogDatabase, vararg documents: CatalogDocument) = RoomCatalogDataSource(
        database = database,
        catalogDocuments = { documents.toList() },
        dispatcher = UnconfinedTestDispatcher(),
    )

    private fun base(targetLocale: String, target: String) =
        CatalogDocument("base", 0, phraseDocument(targetLocale = targetLocale, target = target))

    private fun pack(targetLocale: String, target: String) =
        CatalogDocument("p1", 1, phraseDocument(targetLocale, id = "1000-a1-saludos-001", target = target))

    /** Targets stored for one language, whatever their source. */
    private suspend fun CatalogDatabase.targetsOf(targetLocale: String) =
        catalogDao().phrasesFor(targetLocale, targetLocale).map { it.phrase.target }

    /** Overwrites the rows of a (source, language) with a marker that only survives if it is not re-seeded. */
    private suspend fun CatalogDatabase.mark(catalogSource: String, targetLocale: String) {
        val marked = catalogDao().phrasesFor(targetLocale, targetLocale)
            .map { it.phrase }
            .filter { it.catalogSource == catalogSource }
            .map { it.copy(target = "marker $catalogSource $targetLocale") }
        catalogDao().deletePhrasesFor(catalogSource, targetLocale)
        catalogDao().insertPhrases(marked)
    }

    private fun registry(vararg packs: Pair<String, String>) =
        packs.joinToString(prefix = "[", postfix = "]") { (id, block) ->
            """{ "id": "$id", "blocks": ["$block"], "productId": "$id", "nameKey": "n", "descriptionKey": "d" }"""
        }

    /** Data source reading in-memory assets through [PackagedCatalogDocuments]; [files] maps paths to texts. */
    private fun sourceOfAssets(database: CatalogDatabase, vararg files: Pair<String, String>) =
        RoomCatalogDataSource(
            database = database,
            catalogDocuments = inMemoryPackagedDocuments(files.toMap())::load,
            dispatcher = UnconfinedTestDispatcher(),
        )

    private fun CatalogLoadResult.targets() = (this as CatalogLoadResult.Loaded).phrases.map { it.target }

    // Scenario: Primer arranque siembra el catálogo (spec: phrase-catalog)
    @Test
    fun `given no previous seed when reading phrases then every language is queryable from any other`() = runTest {
        // Given
        val dataSource = source(inMemoryCatalogDatabase()) { threeLanguages() }

        // When
        val ptFromEs = dataSource.phrases(ptPt, esEs)
        val ptFromIt = dataSource.phrases(ptPt, itIt)
        val esFromPt = dataSource.phrases(esEs, ptPt)
        val itFromEs = dataSource.phrases(itIt, esEs)

        // Then
        (ptFromEs as CatalogLoadResult.Loaded).phrases.single().source shouldBe "Buenos días"
        (ptFromIt as CatalogLoadResult.Loaded).phrases.single().source shouldBe "Buongiorno"
        (esFromPt as CatalogLoadResult.Loaded).phrases.single().source shouldBe "Bom dia"
        (itFromEs as CatalogLoadResult.Loaded).phrases.single().target shouldBe "Buongiorno"
    }

    // Scenario: Una frase añadida llega a una instalación ya sembrada (spec: phrase-catalog)
    @Test
    fun `given a seeded catalog when documents add a phrase then both phrases are returned in order`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        source(database) {
            listOf(
                phraseDocument(targetLocale = "pt-PT", target = "Bom dia"),
                phraseDocument(targetLocale = "es-ES", target = "Buenos días"),
            )
        }.phrases(ptPt, esEs)

        // When
        val result = source(database) {
            listOf(
                twoPhraseDocument("pt-PT", "Bom dia", "Boa noite"),
                twoPhraseDocument("es-ES", "Buenos días", "Buenas noches"),
            )
        }.phrases(ptPt, esEs)

        // Then
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.map { it.target to it.source } shouldBe
            listOf("Bom dia" to "Buenos días", "Boa noite" to "Buenas noches")
    }

    // Scenario: Un texto corregido sustituye al anterior sin afectar a otros idiomas (spec: phrase-catalog)
    @Test
    fun `given a corrected text when seeding again then only that language is re-seeded`() = runTest {
        // Given: it-IT con filas borradas a mano para detectar si se vuelve a sembrar
        val database = inMemoryCatalogDatabase()
        source(database) { threeLanguages() }.phrases(ptPt, esEs)
        database.catalogDao().deletePhrasesFor("base", "it-IT")

        // When
        val result = source(database) {
            listOf(
                phraseDocument(targetLocale = "pt-PT", target = "Bom dia (corrigido)"),
                phraseDocument(targetLocale = "it-IT", target = "Buongiorno"),
                phraseDocument(targetLocale = "es-ES", target = "Buenos días"),
            )
        }.phrases(ptPt, esEs)

        // Then
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.single().target shouldBe "Bom dia (corrigido)"
        database.catalogDao().phrasesFor("it-IT", "es-ES").shouldBeEmpty()
    }

    // Scenario: Sin cambio de contenido no se vuelve a sembrar (spec: phrase-catalog)
    @Test
    fun `given identical documents when seeding twice then the catalog is not re-seeded`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        source(database) { threeLanguages() }.phrases(ptPt, esEs)
        database.catalogDao().deletePhrasesFor("base", "pt-PT")

        // When
        val result = source(database) { threeLanguages() }.phrases(ptPt, esEs)

        // Then: la segunda instancia ve la misma huella y no vuelve a insertar las filas borradas
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.shouldBeEmpty()
    }

    // Scenario: Un documento nuevo inválido conserva lo sembrado (spec: phrase-catalog)
    @Test
    fun `given a seeded language when its new document is invalid then the seeded phrases are kept`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        source(database) { threeLanguages() }.phrases(ptPt, esEs)
        val invalid = phraseDocument(targetLocale = "pt-PT", target = "Boa tarde")
            .replace("\"level\": \"A1\"", "\"level\": \"Z9\"")

        // When
        val result = source(database) { listOf(invalid) }.phrases(ptPt, esEs)

        // Then
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.map { it.target } shouldBe listOf("Bom dia")
    }

    private fun revisedDocument(targetLocale: String, revision: Int) =
        phraseDocument(targetLocale = targetLocale).replace("\" }", "\", \"revision\": $revision }")

    private fun CatalogLoadResult.revisions() = (this as CatalogLoadResult.Loaded).phrases.map { it.revision }

    // Scenario: La revisión declarada llega a la frase (spec: phrase-catalog, Revisión de cada frase)
    @Test
    fun `given a phrase with revision 3 when reading it from the tables then it has revision 3`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        val documents = { listOf(revisedDocument("pt-PT", 3), revisedDocument("es-ES", 3)) }
        source(database, documents).phrases(ptPt, esEs)

        // When: a new instance finds the same fingerprints, so it only reads what is stored
        val result = source(database, documents).phrases(ptPt, esEs)

        // Then
        result.revisions() shouldBe listOf(3)
    }

    // Scenario: Una revisión nueva vuelve a sembrar el documento (spec: phrase-catalog, Revisión de cada frase)
    @Test
    fun `given a seeded phrase when its document raises the revision then the new revision is returned`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        source(database) { listOf(revisedDocument("pt-PT", 1), revisedDocument("es-ES", 1)) }.phrases(ptPt, esEs)

        // When
        val result = source(database) { listOf(revisedDocument("pt-PT", 2), revisedDocument("es-ES", 2)) }
            .phrases(ptPt, esEs)

        // Then
        result.revisions() shouldBe listOf(2)
    }

    private val ruRu = LanguageTag("ru-RU")

    private fun russianDocument(romanization: String? = null): String {
        val document = phraseDocument("ru-RU", id = "0000-a1-saludos-002", target = "Добрый день!")
        return if (romanization == null) {
            document
        } else {
            document.replace("\" }", "\", \"romanization\": \"$romanization\" }")
        }
    }

    private fun portugueseDocument() = phraseDocument(id = "0000-a1-saludos-002", target = "Boa tarde!")

    // Scenario: La transliteración declarada llega a la frase (spec: phrase-catalog)
    @Test
    fun `given a phrase with romanization when reading it from the tables then it has that romanization`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        val documents = { listOf(russianDocument("Dobryy den'!"), portugueseDocument()) }
        source(database, documents).phrases(ruRu, ptPt)

        // When: a new instance finds the same fingerprints, so it only reads what is stored
        val result = source(database, documents).phrases(ruRu, ptPt)

        // Then
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.map { it.target to it.romanization } shouldBe listOf("Добрый день!" to "Dobryy den'!")
    }

    // Scenario: Añadir transliteraciones vuelve a sembrar el documento (spec: phrase-catalog)
    @Test
    fun `given a seeded phrase when its document adds a romanization then it is returned with the same revision`() =
        runTest {
            // Given
            val database = inMemoryCatalogDatabase()
            source(database) { listOf(russianDocument(), portugueseDocument()) }.phrases(ruRu, ptPt)

            // When
            val result = source(database) { listOf(russianDocument("Dobryy den'!"), portugueseDocument()) }
                .phrases(ruRu, ptPt)

            // Then
            result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
            result.phrases.map { it.romanization to it.revision } shouldBe listOf("Dobryy den'!" to 1)
        }

    // Scenario: Origen ruso en cirílico (spec: phrase-catalog, El texto de origen nunca es la transliteración)
    @Test
    fun `given a romanized source language when reading phrases then the source text is not romanized`() = runTest {
        // Given
        val dataSource = source(inMemoryCatalogDatabase()) {
            listOf(russianDocument("Dobryy den'!"), portugueseDocument())
        }

        // When
        val result = dataSource.phrases(ptPt, ruRu)

        // Then
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.single().source shouldBe "Добрый день!"
    }

    // Scenario: Resembrar un idioma no cambia el progreso guardado (spec: phrase-catalog)
    @Test
    fun `given saved progress when re-seeding its language then the progress is unchanged`() = runTest {
        // Given
        val catalog = inMemoryCatalogDatabase()
        val practice = inMemoryPracticeDatabase()
        source(catalog) { listOf(phraseDocument(), phraseDocument(targetLocale = "es-ES", target = "Buenos días")) }
            .phrases(ptPt, esEs)
        val progress = PhraseProgressEntity(
            phraseId = "0000-a1-saludos-001",
            targetLocale = "pt-PT",
            level = 2,
            streak = 1,
            answeredInBatch = false,
            dueAtSession = 0,
            batchPosition = null,
        )
        practice.phraseProgressDao().insert(progress)

        // When
        val result = source(catalog) {
            listOf(
                twoPhraseDocument("pt-PT", "Bom dia", "Boa noite"),
                twoPhraseDocument("es-ES", "Buenos días", "Buenas noches"),
            )
        }.phrases(ptPt, esEs)

        // Then
        result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        result.phrases.size shouldBe 2
        practice.phraseProgressDao().all("pt-PT") shouldBe listOf(progress)
        practice.close()
    }

    // Scenario: Primer arranque tras restaurar (spec: data-backup)
    @Test
    fun `given saved progress and no catalog when reading phrases then the catalog is seeded and progress is kept`() =
        runTest {
            // Given: base de catálogo vacía y progreso restaurado en la base de práctica
            val catalog = inMemoryCatalogDatabase()
            val practice = inMemoryPracticeDatabase()
            val progress = PhraseProgressEntity(
                phraseId = "0000-a1-saludos-001",
                targetLocale = "pt-PT",
                level = 2,
                streak = 1,
                answeredInBatch = false,
                dueAtSession = 0,
                batchPosition = null,
            )
            practice.phraseProgressDao().insert(progress)

            // When
            val result = source(catalog) {
                listOf(phraseDocument(), phraseDocument(targetLocale = "es-ES", target = "Buenos días"))
            }.phrases(ptPt, esEs)

            // Then
            result.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
            result.phrases.map { it.target } shouldBe listOf("Bom dia")
            practice.phraseProgressDao().all("pt-PT") shouldBe listOf(progress)
            practice.close()
        }

    // Scenario: Dos idiomas conviven de forma independiente (spec: phrase-catalog)
    @Test
    fun `given two language documents when seeding then both are available independently`() = runTest {
        // Given
        val dataSource = source(inMemoryCatalogDatabase()) {
            listOf(
                phraseDocument(targetLocale = "pt-PT", id = "id-1"),
                phraseDocument(targetLocale = "en-GB", id = "id-1"),
            )
        }

        // When
        val available = dataSource.availableTargetLocales()

        // Then
        available shouldContainExactlyInAnyOrder listOf(ptPt, LanguageTag("en-GB"))
    }

    // Scenario: Un idioma con catálogo inválido no está disponible (spec: phrase-catalog)
    @Test
    fun `given one invalid language document when seeding then the other language is not affected`() = runTest {
        // Given
        val invalid = phraseDocument(targetLocale = "it-IT").replace("\"level\": \"A1\"", "\"level\": \"Z9\"")
        val dataSource = source(inMemoryCatalogDatabase()) { listOf(phraseDocument(), invalid) }

        // When
        val available = dataSource.availableTargetLocales()
        val fromInvalidOrigin = dataSource.phrases(ptPt, itIt)

        // Then
        available shouldBe listOf(ptPt)
        fromInvalidOrigin.shouldBeInstanceOf<CatalogLoadResult.Loaded>()
        fromInvalidOrigin.phrases.shouldBeEmpty()
    }

    // Scenario: Cambiar un paquete no vuelve a sembrar la base (spec: phrase-catalog)
    @Test
    fun `given a seeded base and pack when a pack document changes then only that document is re-seeded`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        val basePt = base("pt-PT", "Bom dia")
        val baseEs = base("es-ES", "Buenos días")
        val packEs = pack("es-ES", "Hasta luego")
        sourceOf(database, basePt, baseEs, pack("pt-PT", "Até logo"), packEs).phrases(ptPt, esEs)
        database.mark("base", "pt-PT")
        database.mark("base", "es-ES")
        database.mark("p1", "es-ES")

        // When
        sourceOf(database, basePt, baseEs, pack("pt-PT", "Até já"), packEs).phrases(ptPt, esEs)

        // Then
        database.targetsOf("pt-PT") shouldBe listOf("marker base pt-PT", "Até já")
        database.targetsOf("es-ES") shouldBe listOf("marker base es-ES", "marker p1 es-ES")
    }

    // Scenario: Cambiar la base no vuelve a sembrar los paquetes (spec: phrase-catalog)
    @Test
    fun `given a seeded base and pack when the base document changes then the pack is kept as it was`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        val packPt = pack("pt-PT", "Até logo")
        sourceOf(database, base("pt-PT", "Bom dia"), packPt).phrases(ptPt, ptPt)
        database.mark("p1", "pt-PT")

        // When
        sourceOf(database, base("pt-PT", "Boa tarde"), packPt).phrases(ptPt, ptPt)

        // Then
        database.targetsOf("pt-PT") shouldBe listOf("Boa tarde", "marker p1 pt-PT")
    }

    // Scenario: Un paquete sin derecho se siembra (spec: phrase-catalog)
    @Test
    fun `given no entitlement when starting for the first time then the pack phrases are seeded`() = runTest {
        // Given: no entitlement fake at all
        val database = inMemoryCatalogDatabase()
        val dataSource = sourceOf(
            database,
            base("pt-PT", "Bom dia"),
            base("es-ES", "Buenos días"),
            pack("pt-PT", "Até logo"),
            pack("es-ES", "Hasta luego"),
        )

        // When
        dataSource.availableTargetLocales()

        // Then
        listOf("pt-PT", "es-ES").map { locale ->
            database.catalogDao().phrasesFor(locale, locale)
                .filter { it.phrase.catalogSource == "p1" }
                .map { it.phrase.target }
        } shouldBe listOf(listOf("Até logo"), listOf("Hasta luego"))
    }

    // Scenario: Un documento de paquete inválido no afecta a la base (spec: phrase-catalog)
    @Test
    fun `given an invalid pack document when reading phrases then the base phrases are returned`() = runTest {
        // Given
        val valid = pack("pt-PT", "Até logo")
        val invalid = valid.copy(text = valid.text.replace("\"level\": \"A1\"", "\"level\": \"Z9\""))
        val dataSource = sourceOf(
            inMemoryCatalogDatabase(),
            base("pt-PT", "Bom dia"),
            base("es-ES", "Buenos días"),
            invalid,
        )

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        result.targets() shouldBe listOf("Bom dia")
    }

    // Scenario: Un paquete del registro aporta sus frases (spec: phrase-catalog)
    @Test
    fun `given a registered pack when reading phrases then base and pack phrases are returned`() = runTest {
        // Given
        val dataSource = sourceOfAssets(
            inMemoryCatalogDatabase(),
            "catalog/phrases-pt-PT.json" to phraseDocument(),
            "catalog/phrases-es-ES.json" to phraseDocument(targetLocale = "es-ES"),
            "catalog/packs.json" to registry("p1" to "1000"),
            "catalog/packs/p1/phrases-pt-PT.json" to phraseDocument(id = "1000-a1-saludos-001"),
            "catalog/packs/p1/phrases-es-ES.json" to phraseDocument("es-ES", id = "1000-a1-saludos-001"),
        )

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        (result as CatalogLoadResult.Loaded).phrases.map { it.id.value } shouldBe
            listOf("0000-a1-saludos-001", "1000-a1-saludos-001")
    }

    // Scenario: Una frase de la base tiene la base como fuente (spec: phrase-sources)
    @Test
    fun `given a base phrase when reading phrases then its source is the base`() = runTest {
        // Given
        val dataSource = sourceOfBaseAndPack(inMemoryCatalogDatabase())

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        result.catalogSourceOf("0000-a1-saludos-001") shouldBe PhraseSource.Base
    }

    // Scenario: Una frase de un paquete tiene ese paquete como fuente (spec: phrase-sources)
    @Test
    fun `given a pack phrase when reading phrases then its source is that pack`() = runTest {
        // Given
        val dataSource = sourceOfBaseAndPack(inMemoryCatalogDatabase())

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        result.catalogSourceOf("1000-a1-saludos-001") shouldBe PhraseSource.Pack(PackId("p1"))
    }

    private fun sourceOfBaseAndPack(database: CatalogDatabase) = sourceOfAssets(
        database,
        "catalog/phrases-pt-PT.json" to phraseDocument(),
        "catalog/phrases-es-ES.json" to phraseDocument(targetLocale = "es-ES"),
        "catalog/packs.json" to registry("p1" to "1000"),
        "catalog/packs/p1/phrases-pt-PT.json" to phraseDocument(id = "1000-a1-saludos-001"),
        "catalog/packs/p1/phrases-es-ES.json" to phraseDocument("es-ES", id = "1000-a1-saludos-001"),
    )

    private fun CatalogLoadResult.catalogSourceOf(id: String) =
        (this as CatalogLoadResult.Loaded).phrases.single { it.id.value == id }.catalogSource

    // Scenario: Un paquete sin documento en un idioma no afecta a los demás (spec: phrase-catalog)
    @Test
    fun `given a pack without one language when reading either direction then only the base is returned`() = runTest {
        // Given
        val dataSource = sourceOfAssets(
            inMemoryCatalogDatabase(),
            "catalog/phrases-pt-PT.json" to phraseDocument(target = "Bom dia"),
            "catalog/phrases-es-ES.json" to phraseDocument(targetLocale = "es-ES", target = "Buenos días"),
            "catalog/packs.json" to registry("p1" to "1000"),
            "catalog/packs/p1/phrases-es-ES.json" to
                phraseDocument("es-ES", id = "1000-a1-saludos-001", target = "Hasta luego"),
        )

        // When
        val esFromPt = dataSource.phrases(esEs, ptPt)
        val ptFromEs = dataSource.phrases(ptPt, esEs)

        // Then
        esFromPt.targets() shouldBe listOf("Buenos días")
        ptFromEs.targets() shouldBe listOf("Bom dia")
    }

    // Scenario: Un registro vacío deja solo la base (spec: phrase-catalog)
    @Test
    fun `given an empty registry when reading phrases then only the base is returned`() = runTest {
        // Given
        val dataSource = sourceOfRegistry("[]")

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        result.targets() shouldBe listOf("Bom dia")
    }

    // Scenario: Un registro malformado no impide cargar la base (spec: phrase-catalog)
    @Test
    fun `given a malformed registry when reading phrases then the base is returned without error`() = runTest {
        // Given
        val dataSource = sourceOfRegistry("not json")

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        result.targets() shouldBe listOf("Bom dia")
    }

    // Scenario: La base va antes que los paquetes y los paquetes siguen el registro (spec: phrase-catalog)
    @Test
    fun `given packs registered as p2 then p1 when reading phrases then base goes first and packs follow`() = runTest {
        // Given
        val dataSource = sourceOfTwoPacks(inMemoryCatalogDatabase(), registry("p2" to "2000", "p1" to "1000"))

        // When
        val result = dataSource.phrases(ptPt, esEs)

        // Then
        result.targets() shouldBe listOf("B1", "B2", "Q1", "P1")
    }

    // Scenario: Reordenar el registro reordena el catálogo sin volver a sembrar (spec: phrase-catalog)
    @Test
    fun `given a seeded catalog when the registry is reordered then packs follow it without re-seeding`() = runTest {
        // Given
        val database = inMemoryCatalogDatabase()
        sourceOfTwoPacks(database, registry("p1" to "1000", "p2" to "2000")).phrases(ptPt, esEs)
        listOf("base", "p1", "p2").forEach { catalogSource ->
            database.mark(catalogSource, "pt-PT")
            database.mark(catalogSource, "es-ES")
        }

        // When
        val result = sourceOfTwoPacks(database, registry("p2" to "2000", "p1" to "1000")).phrases(ptPt, esEs)

        // Then: the markers survive, so no document was seeded again
        result.targets() shouldBe listOf(
            "marker base pt-PT",
            "marker base pt-PT",
            "marker p2 pt-PT",
            "marker p1 pt-PT",
        )
    }

    // Scenario: Un idioma que solo tiene documento de paquete no está disponible (spec: phrase-catalog)
    @Test
    fun `given a language with only a valid pack document when listing languages then it is not available`() = runTest {
        // Given
        val invalidBase = base("it-IT", "Buongiorno")
        val dataSource = sourceOf(
            inMemoryCatalogDatabase(),
            base("pt-PT", "Bom dia"),
            invalidBase.copy(text = invalidBase.text.replace("\"level\": \"A1\"", "\"level\": \"Z9\"")),
            pack("it-IT", "Arrivederci"),
        )

        // When
        val available = dataSource.availableTargetLocales()

        // Then
        available shouldBe listOf(ptPt)
    }

    /** Base with B1 and B2, pack p1 with P1 and pack p2 with Q1, all in pt-PT and es-ES. */
    private fun sourceOfTwoPacks(database: CatalogDatabase, registryText: String): RoomCatalogDataSource {
        val documents = listOf("pt-PT", "es-ES").flatMap { locale ->
            listOf(
                "catalog/phrases-$locale.json" to twoPhraseDocument(locale, "B1", "B2"),
                "catalog/packs/p1/phrases-$locale.json" to
                    phraseDocument(locale, id = "1000-a1-saludos-001", target = "P1"),
                "catalog/packs/p2/phrases-$locale.json" to
                    phraseDocument(locale, id = "2000-a1-saludos-001", target = "Q1"),
            )
        }
        return sourceOfAssets(database, *documents.toTypedArray(), "catalog/packs.json" to registryText)
    }

    /** Base documents plus a pack directory that only counts if [registryText] names it. */
    private fun sourceOfRegistry(registryText: String) = sourceOfAssets(
        inMemoryCatalogDatabase(),
        "catalog/phrases-pt-PT.json" to phraseDocument(target = "Bom dia"),
        "catalog/phrases-es-ES.json" to phraseDocument(targetLocale = "es-ES", target = "Buenos días"),
        "catalog/packs.json" to registryText,
        "catalog/packs/p1/phrases-pt-PT.json" to phraseDocument(id = "1000-a1-saludos-001"),
        "catalog/packs/p1/phrases-es-ES.json" to phraseDocument("es-ES", id = "1000-a1-saludos-001"),
    )
}
