package com.dalmuina.fraseafrase.core.domain.catalog

import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CatalogPhraseTest {

    // Scenario: Campos obligatorios de cada frase (spec: phrase-catalog)
    @Test
    fun `given a complete catalog phrase when building it then keeps every field`() {
        // Given
        val id = PhraseId("0000-a1-saludos-001")

        // When
        val phrase = CatalogPhrase(
            id = id,
            level = CefrLevel.A1,
            topic = Topic("saludos"),
            targetLocale = LanguageTag("pt-PT"),
            sourceLocale = LanguageTag("es-ES"),
            target = "Bom dia, tudo bem?",
            source = "Buenos días, ¿qué tal?",
        )

        // Then
        phrase.id shouldBe id
        phrase.level shouldBe CefrLevel.A1
        phrase.topic shouldBe Topic("saludos")
        phrase.targetLocale shouldBe LanguageTag("pt-PT")
        phrase.sourceLocale shouldBe LanguageTag("es-ES")
        phrase.target shouldBe "Bom dia, tudo bem?"
        phrase.source shouldBe "Buenos días, ¿qué tal?"
    }

    // Scenario: Campos obligatorios de cada frase, texto vacío (spec: phrase-catalog)
    @Test
    fun `given a blank target text when building the phrase then throws IllegalArgumentException`() {
        // When / Then
        shouldThrow<IllegalArgumentException> {
            CatalogPhrase(
                id = PhraseId("0000-a1-saludos-001"),
                level = CefrLevel.A1,
                topic = Topic("saludos"),
                targetLocale = LanguageTag("pt-PT"),
                sourceLocale = LanguageTag("es-ES"),
                target = "",
                source = "Buenos días",
            )
        }
    }

    // Scenario: Una frase sustituida de la tanda activa se presenta como nueva, apoyo (spec: practice-batch)
    @Test
    fun `given no revision when building the phrase then its revision is 1`() {
        // When
        val phrase = aPhrase()

        // Then
        phrase.revision shouldBe 1
    }

    // Scenario: Una frase sustituida de la tanda activa se presenta como nueva, apoyo (spec: practice-batch)
    @Test
    fun `given a revision lower than 1 when building the phrase then throws IllegalArgumentException`() {
        // Given
        val phrase = aPhrase()

        // When / Then
        shouldThrow<IllegalArgumentException> { phrase.copy(revision = 0) }
    }

    // Scenario: Transliteración vacía rechaza la carga, apoyo (spec: phrase-catalog)
    @Test
    fun `given no romanization when building the phrase then it has none`() {
        // When
        val phrase = aPhrase()

        // Then
        phrase.romanization shouldBe null
    }

    // Scenario: Transliteración vacía rechaza la carga, apoyo (spec: phrase-catalog)
    @Test
    fun `given a blank romanization when building the phrase then throws IllegalArgumentException`() {
        // Given
        val phrase = aPhrase()

        // When / Then
        shouldThrow<IllegalArgumentException> { phrase.copy(romanization = "  ") }
    }

    // Scenario: Revelar una frase rusa muestra la transliteración, apoyo (spec: practice-session)
    @Test
    fun `given a romanized phrase when reading the displayed target then it is the romanization`() {
        // When
        val phrase = aPhrase().copy(target = "Добрый день!", romanization = "Dobryy den'!")

        // Then
        phrase.displayedTarget shouldBe "Dobryy den'!"
    }

    // Scenario: Revelar una frase sin transliteración muestra su texto destino, apoyo (spec: practice-session)
    @Test
    fun `given a phrase without romanization when reading the displayed target then it is the target`() {
        // When
        val phrase = aPhrase()

        // Then
        phrase.displayedTarget shouldBe "Bom dia"
    }

    private fun aPhrase(): CatalogPhrase = CatalogPhrase(
        id = PhraseId("0000-a1-saludos-001"),
        level = CefrLevel.A1,
        topic = Topic("saludos"),
        targetLocale = LanguageTag("pt-PT"),
        sourceLocale = LanguageTag("es-ES"),
        target = "Bom dia",
        source = "Buenos días",
    )
}
