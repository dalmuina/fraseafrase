package com.dalmuina.fraseafrase.core.data.catalog

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PackRegistryJsonTest {

    // phrase-catalog: "Registro de paquetes"
    @Test
    fun `given a registry with two packs when parsing then both entries are returned in order`() {
        // Given
        val text = registryOf(entryJson("p1", "1000"), entryJson("p2", "2000"))

        // When
        val entries = PackRegistryJson.parse(text)

        // Then
        entries shouldBe listOf(entry("p1", "1000"), entry("p2", "2000"))
    }

    // phrase-catalog: "Un registro vacío deja solo la base" (parsing part)
    @Test
    fun `given an empty registry when parsing then no entries are returned`() {
        PackRegistryJson.parse("[]").shouldBeEmpty()
    }

    // phrase-catalog: "Un registro malformado no impide cargar la base" (parsing part)
    @Test
    fun `given invalid JSON when parsing then no entries are returned`() {
        PackRegistryJson.parse("[{ not json").shouldBeEmpty()
    }

    // phrase-catalog: "Un registro malformado no impide cargar la base" (parsing part)
    @Test
    fun `given an entry missing a required field when parsing then no entries are returned`() {
        validFields.keys.forEach { field ->
            val text = registryOf(entryJson("p1", "1000"), jsonObject(validFields - field))

            withClue("missing $field") { PackRegistryJson.parse(text).shouldBeEmpty() }
        }
    }

    // phrase-catalog: "Un registro malformado no impide cargar la base" (parsing part)
    @Test
    fun `given an entry with an empty required field when parsing then no entries are returned`() {
        val emptyValues = validFields.keys.map { it to if (it == "blocks") "[]" else "\"\"" } +
            ("blocks" to "[\"\"]")

        emptyValues.forEach { (field, value) ->
            val text = registryOf(entryJson("p1", "1000"), jsonObject(validFields + (field to value)))

            withClue("$field = $value") { PackRegistryJson.parse(text).shouldBeEmpty() }
        }
    }

    // phrase-catalog: "El registro de depuración se añade detrás del principal"
    @Test
    fun `given a main and a debug registry when merging then debug entries go after main entries`() {
        // Given
        val main = registryOf(entryJson("p1", "1000"))
        val debug = registryOf(entryJson("d1", "9000"))

        // When
        val entries = PackRegistryJson.merge(main, debug)

        // Then
        entries shouldBe listOf(entry("p1", "1000"), entry("d1", "9000"))
    }

    // phrase-catalog: "Sin registro de depuración solo cuenta el principal"
    @Test
    fun `given no debug registry when merging then only main entries are returned`() {
        // Given
        val main = registryOf(entryJson("p1", "1000"))

        // When
        val entries = PackRegistryJson.merge(main, debug = null)

        // Then
        entries shouldBe listOf(entry("p1", "1000"))
    }

    // phrase-catalog: "Un paquete con muestras"
    @Test
    fun `given a pack with samples when parsing then its sample ids are read in order`() {
        // Given
        val samples = "[\"1000-a1-saludos-001\", \"1000-a1-familia-001\"]"
        val text = registryOf(jsonObject(validFields + ("sampleIds" to samples)))

        // When
        val entries = PackRegistryJson.parse(text)

        // Then
        entries.single().sampleIds shouldBe listOf("1000-a1-saludos-001", "1000-a1-familia-001")
    }

    // phrase-catalog: "Un paquete sin muestras"
    @Test
    fun `given a pack without sample ids when parsing then it is read without samples`() {
        // Given
        val text = registryOf(entryJson("p1", "1000"))

        // When
        val entries = PackRegistryJson.parse(text)

        // Then
        entries.single().sampleIds.shouldBeEmpty()
    }

    private val validFields = mapOf(
        "id" to "\"p2\"",
        "blocks" to "[\"2000\"]",
        "productId" to "\"pack_p2\"",
        "nameKey" to "\"pack_p2_name\"",
        "descriptionKey" to "\"pack_p2_description\"",
    )

    private fun entry(id: String, block: String) = PackRegistryEntry(
        id = id,
        blocks = listOf(block),
        productId = "pack_$id",
        nameKey = "pack_${id}_name",
        descriptionKey = "pack_${id}_description",
    )

    private fun entryJson(id: String, block: String) = jsonObject(
        mapOf(
            "id" to "\"$id\"",
            "blocks" to "[\"$block\"]",
            "productId" to "\"pack_$id\"",
            "nameKey" to "\"pack_${id}_name\"",
            "descriptionKey" to "\"pack_${id}_description\"",
        ),
    )

    private fun jsonObject(fields: Map<String, String>) =
        fields.entries.joinToString(prefix = "{", postfix = "}") { (key, value) -> "\"$key\": $value" }

    private fun registryOf(vararg entries: String) = entries.joinToString(prefix = "[", postfix = "]")
}
