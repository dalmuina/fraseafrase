package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.Topic
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

// Reglas de permanencia de ids (spec phrase-catalog, ADR-0013): ningún id publicado se retira ni cambia de orden.
class CatalogContractTest {

    // Scenario: Alta de frase nueva al final (spec: phrase-catalog)
    @Test
    fun `given released ids A and B when a new phrase C is appended then the released ids keep their order`() {
        // Given
        val released = listOf("A", "B")
        val current = listOf("A", "B", "C")

        // When / Then
        CatalogContract.retiredIds(released, current).shouldBeEmpty()
        CatalogContract.keepsReleasedPrefix(released, current) shouldBe true
    }

    // Scenario: Ids publicados siguen presentes y en el mismo orden (spec: phrase-catalog)
    @Test
    fun `given released ids A and B when the catalog reorders them then the prefix rule fails`() {
        // Given
        val released = listOf("A", "B")
        val reordered = listOf("B", "A", "C")

        // When / Then
        CatalogContract.keepsReleasedPrefix(released, reordered) shouldBe false
    }

    // Scenario: Catálogo que quita un id publicado devuelve el id retirado (spec: phrase-catalog)
    @Test
    fun `given released ids A and B when the catalog drops B then returns B as retired`() {
        // Given
        val released = listOf("A", "B")
        val current = listOf("A")

        // When
        val retired = CatalogContract.retiredIds(released, current)

        // Then
        retired shouldContainExactly listOf("B")
    }

    // Scenario: Un id publicado del paquete debug que desaparece incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a released debug pack id when its document drops it then it is returned as retired`() {
        // Given
        val id = "9000-a1-saludos-001"
        val released = releasedIdsOf("debug", "pt-PT")
        released shouldContain id

        // When
        val retired = CatalogContract.retiredIds(released, current = released - id)

        // Then
        retired shouldContainExactly listOf(id)
    }

    // Scenario: Retirar un id de un idioma destino no afecta al contrato de otro (spec: phrase-catalog)
    @Test
    fun `given a language that retires a released id when checking each language then only that one fails`() {
        // Given
        val released = mapOf("pt-PT" to listOf("A", "B"), "it-IT" to listOf("A", "B"))
        val current = mapOf("pt-PT" to listOf("A", "B"), "it-IT" to listOf("A"))

        // When
        val retired = released.mapValues { (locale, ids) -> CatalogContract.retiredIds(ids, current.getValue(locale)) }

        // Then
        retired shouldBe mapOf("pt-PT" to emptyList(), "it-IT" to listOf("B"))
    }

    // Scenario: Documentos con los mismos ids cumplen el contrato (spec: phrase-catalog, Ids paralelos)
    @Test
    fun `given two documents with the same ids when checking parallel ids then there are no mismatches`() {
        // Given
        val docs = mapOf("pt-PT" to listOf("A", "B", "C"), "es-ES" to listOf("A", "B", "C"))

        // When / Then
        CatalogContract.parallelIdMismatches(docs).shouldBeEmpty()
    }

    // Scenario: Un documento al que le falta un id incumple el contrato (spec: phrase-catalog, Ids paralelos)
    @Test
    fun `given a document missing an id when checking parallel ids then it reports the missing id`() {
        // Given
        val docs = mapOf("pt-PT" to listOf("A", "B", "C"), "es-ES" to listOf("A", "B"))

        // When
        val mismatches = CatalogContract.parallelIdMismatches(docs)

        // Then
        mismatches["es-ES"]?.missing shouldBe listOf("C")
        mismatches["es-ES"]?.extra shouldBe emptyList()
    }

    // Scenario: Un documento con un id de más incumple el contrato (spec: phrase-catalog, Ids paralelos)
    @Test
    fun `given a document with an extra id when checking parallel ids then it reports the extra id`() {
        // Given
        val docs = mapOf("pt-PT" to listOf("A", "B"), "es-ES" to listOf("A", "B", "D"))

        // When
        val mismatches = CatalogContract.parallelIdMismatches(docs)

        // Then
        mismatches["es-ES"]?.extra shouldBe listOf("D")
        mismatches["es-ES"]?.missing shouldBe emptyList()
    }

    // Scenario: Un id con formato válido cumple el contrato (spec: phrase-catalog, Formato de los ids)
    @Test
    fun `given a well formed id when checking the id format then there are no violations`() {
        formatViolationsOf("0000-a1-saludos-001").shouldBeEmpty()
    }

    // Scenario: Un id sin bloque incumple el contrato (spec: phrase-catalog, Formato de los ids)
    @Test
    fun `given an id without block when checking the id format then it is reported as malformed`() {
        formatViolationsOf("a1-saludos-001") shouldContainExactly
            listOf(IdViolation("a1-saludos-001", IdViolationReason.MALFORMED))
    }

    // Scenario: Un id con número 000 incumple el contrato (spec: phrase-catalog, Formato de los ids)
    @Test
    fun `given an id numbered 000 when checking the id format then it is reported as malformed`() {
        formatViolationsOf("0000-a1-saludos-000") shouldContainExactly
            listOf(IdViolation("0000-a1-saludos-000", IdViolationReason.MALFORMED))
    }

    // Scenario: Un bloque fuera del registro incumple el contrato (spec: phrase-catalog, Formato de los ids)
    @Test
    fun `given an unregistered block when checking the id format then it is reported as unknown block`() {
        formatViolationsOf("1000-a1-saludos-001") shouldContainExactly
            listOf(IdViolation("1000-a1-saludos-001", IdViolationReason.UNKNOWN_BLOCK))
    }

    // Scenario: Un tema fuera de la lista incumple el contrato (spec: phrase-catalog, Formato de los ids)
    @Test
    fun `given an unregistered topic when checking the id format then it is reported as unknown topic`() {
        formatViolationsOf("0000-a1-viajes-001") shouldContainExactly
            listOf(IdViolation("0000-a1-viajes-001", IdViolationReason.UNKNOWN_TOPIC))
    }

    // Scenario: Una frase nueva cuyo nivel no coincide con su id incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given an unreleased phrase with another level than its id when checking birth labels then it is reported`() {
        // Given
        val phrase = targetPhrase("0000-a1-saludos-003", CefrLevel.A2, "saludos")

        // When / Then
        CatalogContract.birthLabelMismatches(listOf(phrase), released = emptySet()) shouldContainExactly
            listOf("0000-a1-saludos-003")
    }

    // Scenario: Una frase nueva cuyo tema no coincide con su id incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given an unreleased phrase with another topic than its id when checking birth labels then it is reported`() {
        // Given
        val phrase = targetPhrase("0000-a1-saludos-003", CefrLevel.A1, "comida")

        // When / Then
        CatalogContract.birthLabelMismatches(listOf(phrase), released = emptySet()) shouldContainExactly
            listOf("0000-a1-saludos-003")
    }

    // Scenario: Una frase publicada reclasificada conserva su id (spec: phrase-catalog)
    @Test
    fun `given a released phrase reclassified when checking birth labels then it is not reported`() {
        // Given
        val phrase = targetPhrase("0000-a1-saludos-001", CefrLevel.A2, "comida")

        // When / Then
        CatalogContract.birthLabelMismatches(listOf(phrase), released = setOf("0000-a1-saludos-001")).shouldBeEmpty()
    }

    // Scenario: El registro de bloques reserva 9000 para depuración (spec: phrase-catalog) - parsing
    @Test
    fun `given a block registry with a debug line when parsing then debug blocks are separated`() {
        // Given
        val lines = listOf("0000", "9000 debug", "")

        // When
        val registry = BlockRegistry.parse(lines)

        // Then
        registry.blocks shouldBe setOf("0000", "9000")
        registry.debugBlocks shouldBe setOf("9000")
    }

    // Scenario: Un registro que no se puede interpretar incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a registry that is not valid json when checking the contract then it is unreadable`() {
        // Given
        val text = "[{ not json"

        // When / Then
        CatalogContract.isUnreadableRegistry(text, PackRegistryJson.parse(text)) shouldBe true
    }

    // Scenario: Un registro que no se puede interpretar incumple el contrato (spec: phrase-catalog) - empty is valid
    @Test
    fun `given an empty registry with whitespace when checking the contract then it is readable`() {
        // Given
        val text = " [\n] \n"

        // When / Then
        CatalogContract.isUnreadableRegistry(text, PackRegistryJson.parse(text)) shouldBe false
    }

    // Scenario: Un directorio de paquete sin registrar incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack directory missing in the registry when checking the contract then it is reported`() {
        // Given
        val packs = listOf(pack("p1", "1000"))

        // When / Then
        CatalogContract.unregisteredPackDirs(setOf("p1", "p9"), packs) shouldContainExactly listOf("p9")
    }

    // Scenario: Un registro correcto cumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a correct registry when checking the contract then there are no violations`() {
        // Given
        val packs = listOf(pack("p1", "1000"), pack("p2", "2000"))

        // When / Then
        CatalogContract.registryViolations(packs, setOf("0000", "1000", "2000")).shouldBeEmpty()
    }

    // Scenario: Un bloque sin registrar incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack with an unregistered block when checking the contract then pack and block are reported`() {
        // Given
        val packs = listOf(pack("p1", "1000", "1001"))

        // When / Then
        CatalogContract.registryViolations(packs, setOf("0000", "1000")) shouldContainExactly
            listOf(RegistryViolation("p1", RegistryViolationReason.UNKNOWN_BLOCK, listOf("1001")))
    }

    // Scenario: Un bloque en dos paquetes incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a block in two packs when checking the contract then it is reported as shared by both`() {
        // Given
        val packs = listOf(pack("p1", "1000"), pack("p2", "1000"))

        // When / Then
        CatalogContract.registryViolations(packs, setOf("0000", "1000")) shouldContainExactly
            listOf(RegistryViolation("1000", RegistryViolationReason.SHARED_BLOCK, listOf("p1", "p2")))
    }

    // Scenario: Un paquete con el bloque de la base incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack using the base block when checking the contract then the pack is reported`() {
        // Given
        val packs = listOf(pack("p1", "0000"))

        // When / Then
        CatalogContract.registryViolations(packs, setOf("0000")) shouldContainExactly
            listOf(RegistryViolation("p1", RegistryViolationReason.BASE_BLOCK))
    }

    // Scenario: Un id de paquete repetido incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given two packs with the same id when checking the contract then the id is reported as duplicate`() {
        // Given
        val packs = listOf(pack("p1", "1000", productId = "one"), pack("p1", "2000", productId = "two"))

        // When / Then
        CatalogContract.registryViolations(packs, setOf("0000", "1000", "2000")) shouldContainExactly
            listOf(RegistryViolation("p1", RegistryViolationReason.DUPLICATE_PACK_ID))
    }

    // Scenario: Un productId repetido incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given two packs with the same product id when checking the contract then it is reported as duplicate`() {
        // Given
        val packs = listOf(pack("p1", "1000", productId = "pack_one"), pack("p2", "2000", productId = "pack_one"))

        // When / Then
        CatalogContract.registryViolations(packs, setOf("0000", "1000", "2000")) shouldContainExactly
            listOf(RegistryViolation("pack_one", RegistryViolationReason.DUPLICATE_PRODUCT_ID, listOf("p1", "p2")))
    }

    // Scenario: Un documento de paquete con solo sus bloques cumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack document with only its blocks when checking document blocks then no id is reported`() {
        // Given
        val ids = listOf("1000-a1-saludos-001", "1001-a1-saludos-001")

        // When / Then
        CatalogContract.foreignBlockIds(ids, setOf("1000", "1001")).shouldBeEmpty()
    }

    // Scenario: Un documento de paquete con un bloque ajeno incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack document with a foreign block when checking document blocks then its id is reported`() {
        // Given
        val ids = listOf("1000-a1-saludos-001", "2000-a1-saludos-001")

        // When / Then
        CatalogContract.foreignBlockIds(ids, setOf("1000")) shouldContainExactly listOf("2000-a1-saludos-001")
    }

    // Scenario: Un documento de la base con un bloque de paquete incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a base document with a pack block when checking document blocks then its id is reported`() {
        // Given
        val ids = listOf("0000-a1-saludos-001", "1000-a1-saludos-001")

        // When / Then
        CatalogContract.foreignBlockIds(ids, setOf("0000")) shouldContainExactly listOf("1000-a1-saludos-001")
    }

    // Scenario: Un paquete con los idiomas de la base cumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack with the base locales when checking pack locales then there are no differences`() {
        // Given
        val base = setOf("pt-PT", "es-ES")

        // When / Then
        CatalogContract.packLocaleMismatches(base, mapOf("p1" to setOf("pt-PT", "es-ES"))).shouldBeEmpty()
    }

    // Scenario: Un paquete al que le falta un idioma incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack missing a locale when checking pack locales then the missing one is reported`() {
        // Given
        val base = setOf("pt-PT", "es-ES")

        // When
        val mismatches = CatalogContract.packLocaleMismatches(base, mapOf("p1" to setOf("pt-PT")))

        // Then
        mismatches shouldBe mapOf("p1" to LocaleMismatch(missing = listOf("es-ES"), extra = emptyList()))
    }

    // Scenario: Un paquete con un idioma de más incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a pack with an extra locale when checking pack locales then the extra one is reported`() {
        // Given
        val base = setOf("pt-PT")

        // When
        val mismatches = CatalogContract.packLocaleMismatches(base, mapOf("p1" to setOf("pt-PT", "it-IT")))

        // Then
        mismatches shouldBe mapOf("p1" to LocaleMismatch(missing = emptyList(), extra = listOf("it-IT")))
    }

    // Scenario: Un paquete del registro principal con bloque de depuración incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a main registry pack with a debug block when checking debug blocks then the pack is reported`() {
        // Given
        val packs = listOf(pack("d1", "9000"))

        // When / Then
        CatalogContract.debugBlockViolations(packs, emptyList(), setOf("9000")) shouldContainExactly listOf("d1")
    }

    // Scenario: Un id de publicación con bloque de depuración incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a release id with a debug block when checking debug blocks then the id is reported`() {
        // Given
        val ids = listOf("0000-a1-saludos-001", "9000-a1-saludos-001")

        // When / Then
        CatalogContract.debugBlockViolations(listOf(pack("p1", "1000")), ids, setOf("9000")) shouldContainExactly
            listOf("9000-a1-saludos-001")
    }

    // Scenario: Cada fuente se compara solo consigo misma (spec: phrase-catalog, Ids paralelos)
    @Test
    fun `given base and pack with different ids when checking parallel ids per source then both pass`() {
        // Given
        val sources = listOf(
            mapOf("pt-PT" to listOf("A", "B"), "es-ES" to listOf("A", "B")),
            mapOf("pt-PT" to listOf("P"), "es-ES" to listOf("P")),
        )

        // When / Then
        sources.forEach { docs -> CatalogContract.parallelIdMismatches(docs).shouldBeEmpty() }
    }

    // Scenario: Muestras correctas (spec: phrase-catalog)
    @Test
    fun `given two samples of each level in every locale when checking samples then there are no violations`() {
        // Given
        val packs = listOf(samplePack(completeSamples))

        // When / Then
        CatalogContract.sampleViolations(packs, sampleDocuments(completeSamples)).shouldBeEmpty()
    }

    // Scenario: Un nivel con una sola muestra incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given one A2 sample when checking samples then the level and its count are reported`() {
        // Given
        val samples = completeSamples - "1000-a2-saludos-002"

        // When
        val violations = CatalogContract.sampleViolations(listOf(samplePack(samples)), sampleDocuments(samples))

        // Then
        violations shouldContainExactly listOf(
            SampleViolation("p1", SampleViolationReason.LEVEL_COUNT, level = CefrLevel.A2, count = 1),
        )
    }

    // Scenario: Una muestra de otro bloque incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a sample of another block when checking samples then it is reported as foreign`() {
        // Given
        val foreign = "0000-a1-saludos-001"
        val samples = completeSamples - "1000-a1-saludos-001" + foreign

        // When
        val violations = CatalogContract.sampleViolations(listOf(samplePack(samples)), sampleDocuments(samples))

        // Then
        violations shouldContainExactly listOf(
            SampleViolation("p1", SampleViolationReason.FOREIGN_BLOCK, sampleId = foreign),
        )
    }

    // Scenario: Una muestra que falta en un idioma incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a sample absent from one locale when checking samples then the id and locale are reported`() {
        // Given
        val missing = "1000-a1-saludos-001"
        val documents = sampleDocuments(completeSamples).toMutableList()
        documents[1] = sampleDocument("es-ES", completeSamples - missing)

        // When
        val violations = CatalogContract.sampleViolations(listOf(samplePack(completeSamples)), documents)

        // Then
        violations shouldContainExactly listOf(
            SampleViolation("p1", SampleViolationReason.MISSING_IN_LOCALE, sampleId = missing, locale = "es-ES"),
        )
    }

    // Scenario: Una muestra repetida incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a repeated sample when checking samples then it is reported as duplicate`() {
        // Given
        val repeated = "1000-a1-saludos-001"
        val samples = completeSamples - "1000-a1-saludos-002" + repeated

        // When
        val violations = CatalogContract.sampleViolations(listOf(samplePack(samples)), sampleDocuments(samples))

        // Then
        violations shouldContain SampleViolation("p1", SampleViolationReason.DUPLICATE, sampleId = repeated)
    }

    // Scenario: Un nivel con una sola muestra incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a registered pack without documents when checking samples then every level is reported empty`() {
        // Given
        val packs = listOf(samplePack(emptyList()))

        // When
        val violations = CatalogContract.sampleViolations(packs, emptyList())

        // Then
        violations shouldContainExactly CefrLevel.entries.map {
            SampleViolation("p1", SampleViolationReason.LEVEL_COUNT, level = it, count = 0)
        }
    }

    // Scenario: Textos completos (spec: phrase-catalog)
    @Test
    fun `given both keys in the seven string files when checking pack texts then there are no violations`(
        @TempDir res: File,
    ) {
        // Given
        textLocales.forEach { writeStrings(res, it, "pack_p1_name", "pack_p1_description") }

        // When
        val violations = CatalogContract.textKeyViolations(listOf(textPack), PackTextResources.read(res))

        // Then
        violations.shouldBeEmpty()
    }

    // Scenario: Una clave que falta en un idioma incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a description key absent in ru when checking pack texts then key and locale are reported`(
        @TempDir res: File,
    ) {
        // Given
        textLocales.forEach { writeStrings(res, it, "pack_p1_name", "pack_p1_description") }
        writeStrings(res, "ru", "pack_p1_name")

        // When
        val violations = CatalogContract.textKeyViolations(listOf(textPack), PackTextResources.read(res))

        // Then
        violations shouldContainExactly listOf(TextKeyViolation("p1", "pack_p1_description", "ru"))
    }

    // Scenario: Una clave que falta en un idioma incumple el contrato (spec: phrase-catalog), whole file missing
    @Test
    fun `given a locale without string file when checking pack texts then both keys are reported`(
        @TempDir res: File,
    ) {
        // Given
        (textLocales - "it").forEach { writeStrings(res, it, "pack_p1_name", "pack_p1_description") }

        // When
        val violations = CatalogContract.textKeyViolations(listOf(textPack), PackTextResources.read(res))

        // Then
        violations shouldContainExactly listOf(
            TextKeyViolation("p1", "pack_p1_name", "it"),
            TextKeyViolation("p1", "pack_p1_description", "it"),
        )
    }

    // Scenario: Textos distintos cumplen el contrato (spec: phrase-catalog)
    @Test
    fun `given two different texts when checking duplicate texts then there are no violations`() {
        // Given
        val documents = listOf(
            textDocument("pt-PT", "0000-a1-saludos-001" to "Bom dia.", "0000-a1-saludos-002" to "Boa tarde."),
        )

        // When / Then
        CatalogContract.duplicateTextViolations(documents).shouldBeEmpty()
    }

    // Scenario: Un texto repetido dentro de un documento incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a text repeated in a document when checking duplicate texts then both ids are reported`() {
        // Given
        val documents = listOf(
            textDocument("pt-PT", "0000-a1-saludos-001" to "Bom dia.", "0000-a1-saludos-002" to "Bom dia."),
        )

        // When
        val violations = CatalogContract.duplicateTextViolations(documents)

        // Then
        violations shouldContainExactly listOf(
            DuplicateTextViolation("pt-PT", "bom dia", listOf("0000-a1-saludos-001", "0000-a1-saludos-002")),
        )
    }

    // Scenario: Un texto repetido entre la base y un paquete incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a text repeated in base and pack when checking duplicate texts then both ids are reported`() {
        // Given
        val documents = listOf(
            textDocument("pt-PT", "0000-a1-saludos-001" to "Bom dia."),
            textDocument("pt-PT", "1000-a1-viajes-001" to "Bom dia.", source = "travel"),
        )

        // When
        val violations = CatalogContract.duplicateTextViolations(documents)

        // Then
        violations.map { it.locale to it.ids } shouldContainExactly
            listOf("pt-PT" to listOf("0000-a1-saludos-001", "1000-a1-viajes-001"))
    }

    // Scenario: Un texto repetido entre dos paquetes incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a text repeated in two packs when checking duplicate texts then both ids are reported`() {
        // Given
        val documents = listOf(
            textDocument("pt-PT", "1000-a1-viajes-001" to "Bom dia.", source = "p1"),
            textDocument("pt-PT", "2000-a1-viajes-001" to "Bom dia.", source = "p2"),
        )

        // When
        val violations = CatalogContract.duplicateTextViolations(documents)

        // Then
        violations.map { it.locale to it.ids } shouldContainExactly
            listOf("pt-PT" to listOf("1000-a1-viajes-001", "2000-a1-viajes-001"))
    }

    // Scenario: El mismo texto en dos idiomas no incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given the same text in two languages when checking duplicate texts then there are no violations`() {
        // Given
        val documents = listOf(
            textDocument("it-IT", "0000-a1-saludos-001" to "Ciao."),
            textDocument("pt-PT", "0000-a1-saludos-001" to "Ciao."),
        )

        // When / Then
        CatalogContract.duplicateTextViolations(documents).shouldBeEmpty()
    }

    // Scenario: Mayúsculas, puntuación y espacios no distinguen dos textos (spec: phrase-catalog)
    @Test
    fun `given texts differing in case punctuation and spaces when checking duplicate texts then they are reported`() {
        // Given
        val documents = listOf(
            textDocument(
                "es-ES",
                "0000-a2-compras-001" to "¿Puedo pagar con tarjeta?",
                "0000-a2-compras-002" to "  puedo PAGAR   con tarjeta. ",
            ),
        )

        // When
        val violations = CatalogContract.duplicateTextViolations(documents)

        // Then
        violations shouldContainExactly listOf(
            DuplicateTextViolation(
                "es-ES",
                "puedo pagar con tarjeta",
                listOf("0000-a2-compras-001", "0000-a2-compras-002"),
            ),
        )
    }

    // Scenario: Mayúsculas, puntuación y espacios no distinguen dos textos (spec: phrase-catalog), no-break space
    @Test
    fun `given texts differing in a no break space when checking duplicate texts then they are reported`() {
        // Given
        val documents = listOf(
            textDocument("fr-FR", "0000-a1-saludos-001" to "Ça va\u00A0?", "0000-a1-saludos-002" to "Ça va ?"),
        )

        // When
        val violations = CatalogContract.duplicateTextViolations(documents)

        // Then
        violations shouldContainExactly listOf(
            DuplicateTextViolation("fr-FR", "ça va", listOf("0000-a1-saludos-001", "0000-a1-saludos-002")),
        )
    }

    // Requirement: Normalización del texto en el contrato de textos únicos (spec: phrase-catalog), NFC form
    @Test
    fun `given composed and decomposed accents when checking duplicate texts then they are reported`() {
        // Given
        val documents = listOf(
            textDocument("pt-PT", "0000-a1-saludos-001" to "Está.", "0000-a1-saludos-002" to "Esta\u0301."),
        )

        // When
        val violations = CatalogContract.duplicateTextViolations(documents)

        // Then
        violations shouldContainExactly listOf(
            DuplicateTextViolation("pt-PT", "está", listOf("0000-a1-saludos-001", "0000-a1-saludos-002")),
        )
    }

    // Scenario: Las letras acentuadas sí distinguen dos textos (spec: phrase-catalog)
    @Test
    fun `given texts differing in an accent when checking duplicate texts then there are no violations`() {
        // Given
        val documents = listOf(
            textDocument("pt-PT", "0000-a1-saludos-001" to "Está.", "0000-a1-saludos-002" to "Esta."),
        )

        // When / Then
        CatalogContract.duplicateTextViolations(documents).shouldBeEmpty()
    }

    // Scenario: Ninguna frase con transliteración cumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a document without any romanization when checking presence then there are no violations`() {
        // Given
        val documents = listOf(
            romanizedDocument("pt-PT", "0000-a1-saludos-001" to null, "0000-a1-saludos-002" to null),
        )

        // When / Then
        CatalogContract.romanizationPresenceViolations(documents).shouldBeEmpty()
    }

    // Scenario: Todas las frases con transliteración cumplen el contrato (spec: phrase-catalog)
    @Test
    fun `given a document with every phrase romanized when checking presence then there are no violations`() {
        // Given
        val documents = listOf(
            romanizedDocument(
                "ru-RU",
                "0000-a1-saludos-001" to "Privet!",
                "0000-a1-saludos-002" to "Dobryy den'!",
                "0000-a1-saludos-003" to "Poka!",
            ),
        )

        // When / Then
        CatalogContract.romanizationPresenceViolations(documents).shouldBeEmpty()
    }

    // Scenario: Una frase sin transliteración en un documento que la usa incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given one phrase without romanization in a romanized document when checking presence then it is reported`() {
        // Given
        val documents = listOf(
            romanizedDocument(
                "ru-RU",
                "1000-a1-viajes-001" to "Bilet.",
                "1000-a1-viajes-002" to null,
                "1000-a1-viajes-003" to "Poyezd.",
                source = "travel",
            ),
        )

        // When
        val violations = CatalogContract.romanizationPresenceViolations(documents)

        // Then
        violations shouldContainExactly
            listOf(RomanizationPresenceViolation("travel", "ru-RU", listOf("1000-a1-viajes-002")))
    }

    // Scenario: Transliteración latina cumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a latin romanization when checking its script then there are no violations`() {
        // Given
        val documents = listOf(romanizedDocument("ru-RU", "0000-a1-saludos-002" to "Dobryy den'!"))

        // When / Then
        CatalogContract.romanizationScriptViolations(documents).shouldBeEmpty()
    }

    // Requirement: La transliteración solo usa alfabeto latino (spec: phrase-catalog), digits and punctuation
    @Test
    fun `given ascii digits and unicode punctuation when checking the script then there are no violations`() {
        // Given
        val documents = listOf(romanizedDocument("ru-RU", "0000-a1-saludos-002" to "«Ob\\\"yekt» — 25, da?"))

        // When / Then
        CatalogContract.romanizationScriptViolations(documents).shouldBeEmpty()
    }

    // Scenario: Una letra cirílica en la transliteración incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a cyrillic letter in a romanization when checking its script then it is reported`() {
        // Given
        val documents = listOf(romanizedDocument("ru-RU", "0000-a1-saludos-002" to "Dobryй den'!"))

        // When
        val violations = CatalogContract.romanizationScriptViolations(documents)

        // Then
        violations shouldContainExactly
            listOf(RomanizationScriptViolation("base", "ru-RU", "0000-a1-saludos-002", 'й'))
    }

    // Scenario: Una letra con diacrítico incumple el contrato (spec: phrase-catalog)
    @Test
    fun `given a letter with a diacritic in a romanization when checking its script then it is reported`() {
        // Given
        val documents = listOf(romanizedDocument("ru-RU", "0000-a1-saludos-002" to "Dobryĭ den'!"))

        // When
        val violations = CatalogContract.romanizationScriptViolations(documents)

        // Then
        violations.map { it.character } shouldContainExactly listOf('ĭ')
    }

    // Requirement: La transliteración solo usa alfabeto latino (spec: phrase-catalog), non ASCII digits and spaces
    @Test
    fun `given non ascii digits or spaces in a romanization when checking its script then they are reported`() {
        // Given
        val documents = listOf(
            romanizedDocument("ru-RU", "0000-a1-saludos-001" to "Dom \u0663", "0000-a1-saludos-002" to "Da\u00A0net"),
        )

        // When
        val violations = CatalogContract.romanizationScriptViolations(documents)

        // Then
        violations.map { it.character } shouldContainExactly listOf('\u0663', '\u00A0')
    }

    private val textLocales = listOf("default", "es", "pt", "fr", "de", "it", "ru")

    private val textPack =
        pack("p1", "1000").copy(nameKey = "pack_p1_name", descriptionKey = "pack_p1_description")

    private fun writeStrings(res: File, locale: String, vararg keys: String) {
        val dir = File(res, if (locale == "default") "values" else "values-$locale").apply { mkdirs() }
        val strings = keys.joinToString("") { """<string name="$it">Text</string>""" }
        File(dir, "strings.xml").writeText("""<?xml version="1.0" encoding="utf-8"?><resources>$strings</resources>""")
    }

    /** Two sample ids of block 1000 for each level. */
    private val completeSamples = CefrLevel.entries.flatMap { level ->
        (1..2).map { "1000-${level.name.lowercase()}-saludos-00$it" }
    }

    private fun samplePack(samples: List<String>) = pack("p1", "1000").copy(sampleIds = samples)

    /** Document of pack p1 whose phrases take the level written in their id. */
    private fun sampleDocument(locale: String, ids: List<String>): CatalogTreeDocument {
        val phrases = ids.distinct().joinToString { id ->
            val level = id.split('-')[1].uppercase()
            """{ "id": "$id", "level": "$level", "topic": "saludos", "target": "Bom dia" }"""
        }
        val text = """{ "schemaVersion": 1, "targetLocale": "$locale", "phrases": [$phrases] }"""
        return CatalogTreeDocument("p1", locale, text)
    }

    private fun sampleDocuments(ids: List<String>) =
        listOf(sampleDocument("pt-PT", ids), sampleDocument("es-ES", ids))

    /** Document of [source] whose phrases take the level and topic written in their id. */
    private fun textDocument(
        locale: String,
        vararg texts: Pair<String, String>,
        source: String = "base",
    ): CatalogTreeDocument {
        val phrases = texts.joinToString { (id, target) ->
            val (_, level, topic) = id.split('-')
            """{ "id": "$id", "level": "${level.uppercase()}", "topic": "$topic", "target": "$target" }"""
        }
        val text = """{ "schemaVersion": 1, "targetLocale": "$locale", "phrases": [$phrases] }"""
        return CatalogTreeDocument(source, locale, text)
    }

    /** Document of [source] whose phrases declare the given romanization, or none when it is null. */
    private fun romanizedDocument(
        locale: String,
        vararg romanizations: Pair<String, String?>,
        source: String = "base",
    ): CatalogTreeDocument {
        val phrases = romanizations.joinToString { (id, romanization) ->
            val (_, level, topic) = id.split('-')
            val field = romanization?.let { """, "romanization": "$it"""" }.orEmpty()
            """{ "id": "$id", "level": "${level.uppercase()}", "topic": "$topic", "target": "Да"$field }"""
        }
        val text = """{ "schemaVersion": 1, "targetLocale": "$locale", "phrases": [$phrases] }"""
        return CatalogTreeDocument(source, locale, text)
    }

    private fun pack(id: String, vararg blocks: String, productId: String = "product_$id") =
        PackRegistryEntry(id, blocks.toList(), productId, nameKey = "name", descriptionKey = "description")

    private fun formatViolationsOf(id: String) =
        CatalogContract.idFormatViolations(listOf(id), blocks = setOf("0000"), topics = setOf("saludos"))

    private fun targetPhrase(id: String, level: CefrLevel, topic: String) =
        TargetPhrase(PhraseId(id), level, Topic(topic), LanguageTag("pt-PT"), target = "Bom dia")
}
