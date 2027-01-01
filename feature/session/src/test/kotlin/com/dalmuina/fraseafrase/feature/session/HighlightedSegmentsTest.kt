package com.dalmuina.fraseafrase.feature.session

import com.dalmuina.fraseafrase.core.designsystem.component.DsInfoBannerSegment
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class HighlightedSegmentsTest {

    // Scenario: Destacados según el orden de la traducción (interface-localization)
    @Test
    fun `given the badge name before the count when composing the banner then both are highlighted`() {
        // Given
        val text = "Per il distintivo Bronzo ti mancano 2 risposte"

        // When
        val segments = highlightedSegments(text, listOf("2", "Bronzo"))

        // Then
        segments shouldBe listOf(
            plain("Per il distintivo "),
            emphasized("Bronzo"),
            plain(" ti mancano "),
            emphasized("2"),
            plain(" risposte"),
        )
        segments.joinToString(separator = "") { it.text } shouldBe text
    }

    // Scenario: Destacados según el orden de la traducción (interface-localization)
    @Test
    fun `given the count before the badge name when composing the banner then both are highlighted`() {
        // Given
        val text = "Te faltan 2 aciertos para la insignia Bronce"

        // When
        val segments = highlightedSegments(text, listOf("2", "Bronce"))

        // Then
        segments shouldBe listOf(
            plain("Te faltan "),
            emphasized("2"),
            plain(" aciertos para la insignia "),
            emphasized("Bronce"),
        )
    }

    // Scenario: Destacados según el orden de la traducción (design D4: every occurrence)
    @Test
    fun `given a fragment that appears twice when composing the banner then every occurrence is highlighted`() {
        // Given
        val text = "2 de 2"

        // When
        val segments = highlightedSegments(text, listOf("2"))

        // Then
        segments shouldBe listOf(emphasized("2"), plain(" de "), emphasized("2"))
    }

    // Scenario: Destacados según el orden de la traducción (design D4: exact, case-sensitive match)
    @Test
    fun `given a fragment missing with that case when composing the banner then the text is not highlighted`() {
        // Given
        val text = "Insignia de oro"

        // When
        val segments = highlightedSegments(text, listOf("Oro"))

        // Then
        segments shouldBe listOf(plain(text))
    }

    // Scenario: Destacados según el orden de la traducción (design D4: no overlaps)
    @Test
    fun `given overlapping fragments when composing the banner then no text is duplicated`() {
        // Given
        val text = "Rango 1 ya"

        // When
        val segments = highlightedSegments(text, listOf("1", "Rango 1"))

        // Then
        segments shouldBe listOf(emphasized("Rango 1"), plain(" ya"))
    }

    private fun plain(text: String) = DsInfoBannerSegment(text = text)

    private fun emphasized(text: String) = DsInfoBannerSegment(text = text, emphasized = true)
}
