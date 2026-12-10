package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadError
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class CatalogJsonTest {

    private val targetPhrase = """
        { "id": "0000-a1-saludos-001", "level": "A1", "topic": "saludos", "target": "Bom dia, tudo bem?" }
    """.trimIndent()

    private fun phraseDocument(
        schemaVersion: String = "\"schemaVersion\": 1,",
        targetLocale: String = "\"targetLocale\": \"pt-PT\",",
        phrases: String = "[ $targetPhrase ]",
    ) = """
        {
          $schemaVersion
          $targetLocale
          "phrases": $phrases
        }
    """.trimIndent()

    // Scenario: Frase hereda los locales de la raíz (spec: phrase-catalog, Locales por frase)
    @Test
    fun `given a phrase document without sourceLocale when parsing then every phrase inherits targetLocale`() {
        // When
        val result = CatalogJson.parsePhrases(phraseDocument())

        // Then
        result.shouldBeInstanceOf<CatalogParseResult.PhrasesParsed>()
        result.phrases.single().targetLocale shouldBe LanguageTag("pt-PT")
    }

    // Scenario: Esquema desconocido se rechaza (spec: phrase-catalog, Formato del catálogo de frases)
    @Test
    fun `given a document with schemaVersion 2 when parsing then it fails with the unsupported version`() {
        // When
        val result = CatalogJson.parsePhrases(phraseDocument(schemaVersion = "\"schemaVersion\": 2,"))

        // Then
        result shouldBe CatalogParseResult.Failed(CatalogLoadError.UnsupportedSchemaVersion(2))
    }

    private fun documentWithRevision(revision: String) =
        phraseDocument(phrases = "[ ${targetPhrase.replace(" }", ", \"revision\": $revision }")} ]")

    // Scenario: Frase sin revisión tiene revisión 1 (spec: phrase-catalog, Revisión de cada frase)
    @Test
    fun `given a phrase without revision when parsing then it has revision 1`() {
        // When
        val result = CatalogJson.parsePhrases(phraseDocument())

        // Then
        result.shouldBeInstanceOf<CatalogParseResult.PhrasesParsed>()
        result.phrases.single().revision shouldBe 1
    }

    // Scenario: La revisión declarada llega a la frase (spec: phrase-catalog, Revisión de cada frase)
    @Test
    fun `given a phrase with revision 3 when parsing then it has revision 3`() {
        // When
        val result = CatalogJson.parsePhrases(documentWithRevision("3"))

        // Then
        result.shouldBeInstanceOf<CatalogParseResult.PhrasesParsed>()
        result.phrases.single().revision shouldBe 3
    }

    // Scenario: Revisión cero rechaza la carga (spec: phrase-catalog, Revisión de cada frase)
    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `given a phrase with a revision below 1 when parsing then it fails indicating the phrase`(revision: String) {
        // When
        val result = CatalogJson.parsePhrases(documentWithRevision(revision))

        // Then
        result shouldBe CatalogParseResult.Failed(
            CatalogLoadError.InvalidPhrase("0000-a1-saludos-001", "revision"),
        )
    }

    // Scenario: Revisión no entera rechaza la carga (spec: phrase-catalog, Revisión de cada frase)
    @ParameterizedTest
    @ValueSource(strings = ["\"2\"", "2.5", "true", "[2]", "{}"])
    fun `given a phrase with a non integer revision when parsing then the document is malformed`(revision: String) {
        // When
        val result = CatalogJson.parsePhrases(documentWithRevision(revision))

        // Then
        result shouldBe CatalogParseResult.Failed(CatalogLoadError.MalformedDocument)
    }

    private fun documentWithRomanization(romanization: String) =
        phraseDocument(phrases = "[ ${targetPhrase.replace(" }", ", \"romanization\": \"$romanization\" }")} ]")

    // Scenario: Frase sin transliteración (spec: phrase-catalog)
    @Test
    fun `given a phrase without romanization when parsing then it has no romanization`() {
        // When
        val result = CatalogJson.parsePhrases(phraseDocument())

        // Then
        result.shouldBeInstanceOf<CatalogParseResult.PhrasesParsed>()
        result.phrases.single().romanization shouldBe null
    }

    // Scenario: La transliteración declarada llega a la frase (spec: phrase-catalog)
    @Test
    fun `given a phrase with romanization when parsing then it has that romanization`() {
        // When
        val result = CatalogJson.parsePhrases(documentWithRomanization("Dobryy den'!"))

        // Then
        result.shouldBeInstanceOf<CatalogParseResult.PhrasesParsed>()
        result.phrases.single().romanization shouldBe "Dobryy den'!"
    }

    // Scenario: Transliteración vacía rechaza la carga (spec: phrase-catalog)
    @ParameterizedTest
    @ValueSource(strings = ["", "  "])
    fun `given a phrase with a blank romanization when parsing then it fails indicating the phrase`(
        romanization: String,
    ) {
        // When
        val result = CatalogJson.parsePhrases(documentWithRomanization(romanization))

        // Then
        result shouldBe CatalogParseResult.Failed(
            CatalogLoadError.InvalidPhrase("0000-a1-saludos-001", "romanization"),
        )
    }
}
