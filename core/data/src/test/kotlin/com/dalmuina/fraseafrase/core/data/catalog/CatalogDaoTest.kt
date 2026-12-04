package com.dalmuina.fraseafrase.core.data.catalog

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

// Requirement: Persistencia y resembrado del catálogo en Room (spec: phrase-catalog) — self-JOIN between languages
class CatalogDaoTest {

    private fun phrase(
        id: String,
        targetLocale: String,
        target: String,
        level: String = "A1",
        position: Int = 0,
    ) = CatalogPhraseEntity(
        catalogSource = "base",
        catalogSourceOrder = 0,
        id = id,
        targetLocale = targetLocale,
        position = position,
        level = level,
        topic = "saludos",
        target = target,
        revision = 1,
    )

    private fun pack(id: String, catalogSource: String, catalogSourceOrder: Int, targetLocale: String = "pt-PT") =
        phrase(id = id, targetLocale = targetLocale, target = "x")
            .copy(catalogSource = catalogSource, catalogSourceOrder = catalogSourceOrder)

    // Scenario: El origen sale del texto destino del otro idioma (spec: phrase-catalog)
    @Test
    fun `given phrases of pt-PT and es-ES when querying pt-PT from es-ES then the source is the es-ES target`() =
        runTest {
            // Given
            val dao = inMemoryCatalogDatabase().catalogDao()
            dao.insertPhrases(
                listOf(
                    phrase(id = "0000-a1-saludos-001", targetLocale = "pt-PT", target = "Bom dia", level = "A1"),
                    phrase(id = "0000-a1-saludos-001", targetLocale = "es-ES", target = "Buenos días", level = "A2"),
                ),
            )

            // When
            val found = dao.phrasesFor(targetLocale = "pt-PT", sourceLocale = "es-ES")

            // Then
            val row = found.single()
            row.phrase.id shouldBe "0000-a1-saludos-001"
            row.phrase.target shouldBe "Bom dia"
            row.phrase.level shouldBe "A1"
            row.phrase.targetLocale shouldBe "pt-PT"
            row.source shouldBe "Buenos días"
            row.sourceLocale shouldBe "es-ES"
        }

    // Scenario: Un par sin fichero propio está disponible (spec: phrase-catalog)
    @Test
    fun `given phrases of fr-FR and de-DE when querying de-DE from fr-FR then every phrase is returned`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.insertPhrases(
            listOf(
                phrase(id = "a", targetLocale = "de-DE", target = "Guten Morgen", position = 0),
                phrase(id = "b", targetLocale = "de-DE", target = "Danke", position = 1),
                phrase(id = "a", targetLocale = "fr-FR", target = "Bonjour", position = 0),
                phrase(id = "b", targetLocale = "fr-FR", target = "Merci", position = 1),
            ),
        )

        // When
        val found = dao.phrasesFor(targetLocale = "de-DE", sourceLocale = "fr-FR")

        // Then
        found.map { it.phrase.id to it.source } shouldBe listOf("a" to "Bonjour", "b" to "Merci")
    }

    // Scenario: Un idioma de origen con documento inválido no devuelve frases (spec: phrase-catalog)
    @Test
    fun `given a source locale without seeded phrases when querying then the list is empty`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.insertPhrases(listOf(phrase(id = "a", targetLocale = "pt-PT", target = "Bom dia")))

        // When
        val found = dao.phrasesFor(targetLocale = "pt-PT", sourceLocale = "it-IT")

        // Then
        found.shouldBeEmpty()
    }

    // Requirement: Persistencia y resembrado del catálogo en Room - deleting a language keeps the others
    @Test
    fun `given phrases of two target locales when deleting one locale then the other is kept`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.insertPhrases(listOf(phrase(id = "a", targetLocale = "pt-PT", target = "Bom dia")))
        dao.insertPhrases(listOf(phrase(id = "b", targetLocale = "en-GB", target = "Bom dia")))

        // When
        dao.deletePhrasesFor(catalogSource = "base", targetLocale = "pt-PT")

        // Then
        dao.targetLocales() shouldBe listOf("en-GB")
    }

    // Requirement: Persistencia y resembrado del catálogo en Room - deleting a source keeps another one of the
    // same language
    @Test
    fun `given two sources of the same locale when deleting one source then the other is kept`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.insertPhrases(
            listOf(
                phrase(id = "a", targetLocale = "pt-PT", target = "Bom dia"),
                phrase(id = "b", targetLocale = "pt-PT", target = "Obrigado").copy(catalogSource = "p1"),
                phrase(id = "a", targetLocale = "es-ES", target = "Buenos días"),
                phrase(id = "b", targetLocale = "es-ES", target = "Gracias").copy(catalogSource = "p1"),
            ),
        )

        // When
        dao.deletePhrasesFor(catalogSource = "p1", targetLocale = "pt-PT")

        // Then
        dao.phrasesFor(targetLocale = "pt-PT", sourceLocale = "es-ES").map { it.phrase.id } shouldBe listOf("a")
        dao.phrasesFor(targetLocale = "es-ES", sourceLocale = "es-ES").map { it.phrase.id } shouldBe listOf("a", "b")
    }

    // Requirement: Persistencia y resembrado del catálogo en Room - catalog order by source and position
    @Test
    fun `given phrases of several sources when querying then they are ordered by source order and position`() =
        runTest {
            // Given
            val dao = inMemoryCatalogDatabase().catalogDao()
            dao.insertPhrases(
                listOf(
                    pack(id = "p2-0", catalogSource = "p2", catalogSourceOrder = 2),
                    phrase(id = "base-1", targetLocale = "pt-PT", target = "x", position = 1),
                    pack(id = "p1-0", catalogSource = "p1", catalogSourceOrder = 1),
                    phrase(id = "base-0", targetLocale = "pt-PT", target = "x", position = 0),
                ),
            )

            // When
            val found = dao.phrasesFor(targetLocale = "pt-PT", sourceLocale = "pt-PT")

            // Then
            found.map { it.phrase.id } shouldBe listOf("base-0", "base-1", "p1-0", "p2-0")
        }

    // Requirement: Persistencia y resembrado del catálogo en Room - the source text is a language, not a catalog source
    @Test
    fun `given a pack phrase when querying then the source is the other locale target and not the catalog source`() =
        runTest {
            // Given
            val dao = inMemoryCatalogDatabase().catalogDao()
            dao.insertPhrases(
                listOf(
                    phrase(id = "a", targetLocale = "pt-PT", target = "Bom dia").copy(catalogSource = "p1"),
                    phrase(id = "a", targetLocale = "es-ES", target = "Buenos días").copy(catalogSource = "p1"),
                ),
            )

            // When
            val row = dao.phrasesFor(targetLocale = "pt-PT", sourceLocale = "es-ES").single()

            // Then
            row.source shouldBe "Buenos días"
            row.phrase.catalogSource shouldBe "p1"
        }

    // Requirement: Persistencia y resembrado del catálogo en Room - available languages come from the base
    @Test
    fun `given a locale only present in a pack when querying target locales then it is not listed`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.insertPhrases(
            listOf(
                phrase(id = "a", targetLocale = "pt-PT", target = "Bom dia"),
                phrase(id = "b", targetLocale = "fr-FR", target = "Bonjour").copy(catalogSource = "p1"),
            ),
        )

        // When / Then
        dao.targetLocales() shouldBe listOf("pt-PT")
    }

    // Requirement: Persistencia y resembrado del catálogo en Room - reordering a source without seeding again
    @Test
    fun `given rows of a source when updating its order then every row of that source changes`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.insertPhrases(
            listOf(
                pack(id = "a", catalogSource = "p1", catalogSourceOrder = 1),
                pack(id = "a", targetLocale = "es-ES", catalogSource = "p1", catalogSourceOrder = 1),
                pack(id = "b", catalogSource = "p2", catalogSourceOrder = 2),
            ),
        )

        // When
        dao.updateSourceOrder(catalogSource = "p1", catalogSourceOrder = 3)

        // Then
        val portuguese = dao.phrasesFor(targetLocale = "pt-PT", sourceLocale = "pt-PT")
        portuguese.map { it.phrase.id to it.phrase.catalogSourceOrder } shouldBe listOf("b" to 2, "a" to 3)
        val spanish = dao.phrasesFor(targetLocale = "es-ES", sourceLocale = "es-ES")
        spanish.map { it.phrase.catalogSourceOrder } shouldBe listOf(3)
    }

    // Requirement: Persistencia y resembrado del catálogo en Room - content hash per language
    @Test
    fun `given content hashes of two locales when querying seedVersionFor then each is independent`() = runTest {
        // Given
        val dao = inMemoryCatalogDatabase().catalogDao()
        dao.upsertSeedVersion(CatalogSeedVersionEntity("base", "pt-PT", contentHash = "pt-hash"))
        dao.upsertSeedVersion(CatalogSeedVersionEntity("base", "es-ES", contentHash = "es-hash"))

        // When / Then
        dao.seedVersionFor("base", "pt-PT")?.contentHash shouldBe "pt-hash"
        dao.seedVersionFor("base", "es-ES")?.contentHash shouldBe "es-hash"
    }
}
