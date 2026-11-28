package com.dalmuina.fraseafrase

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

// Scenarios from spec interface-localization (design D8): "Idioma sin traducción" and
// "Plural con un idioma de dispositivo sin traducción".
class InterfaceLocaleTest {

    // Scenario: Idioma sin traducción
    @Test
    fun `given only an untranslated language when deciding then spanish is forced`() {
        // Given
        val languageTags = listOf("ja-JP")

        // When
        val forced = shouldForceSpanish(languageTags)

        // Then
        forced shouldBe true
    }

    // Scenario: Idioma sin traducción
    @Test
    fun `given several untranslated languages when deciding then spanish is forced`() {
        // Given
        val languageTags = listOf("ja-JP", "ko-KR")

        // When
        val forced = shouldForceSpanish(languageTags)

        // Then
        forced shouldBe true
    }

    // Scenario: Idioma sin traducción
    @Test
    fun `given basque as the only language when deciding then spanish is forced`() {
        // Given
        val languageTags = listOf("eu-ES")

        // When
        val forced = shouldForceSpanish(languageTags)

        // Then
        forced shouldBe true
    }

    // Scenario: Idioma sin traducción (a translated language further down the list is respected)
    @Test
    fun `given a translated second language when deciding then spanish is not forced`() {
        // Given
        val languageTags = listOf("ja-JP", "en-US")

        // When
        val forced = shouldForceSpanish(languageTags)

        // Then
        forced shouldBe false
    }

    // Scenario: Idioma sin traducción (only the language subtag is compared)
    @Test
    fun `given a translated language from another region when deciding then spanish is not forced`() {
        // Given
        val languageTags = listOf("es-MX")

        // When
        val forced = shouldForceSpanish(languageTags)

        // Then
        forced shouldBe false
    }
}
