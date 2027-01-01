package com.dalmuina.fraseafrase.core.designsystem.component

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DsLanguageOptionTest {

    // Scenario: Los nombres de los idiomas no se traducen (spec: interface-localization)
    @Test
    fun `given a supported language code when building its option then it shows the native name`() {
        // Given/When/Then: every supported code keeps its code and shows its native name
        mapOf(
            "pt-PT" to "Português (Portugal)",
            "es-ES" to "Español (España)",
            "it-IT" to "Italiano (Italia)",
            "en-GB" to "English (UK)",
            "de-DE" to "Deutsch (Deutschland)",
            "fr-FR" to "Français (France)",
            "ru-RU" to "Русский (Россия)",
        ).forEach { (code, name) ->
            dsLanguageOption(code) shouldBe DsLanguageOption(code = code, displayName = name)
        }
    }

    // Scenario: Los nombres de los idiomas no se traducen (spec: interface-localization) - an unknown
    // code keeps its value as the name, so the option is not lost
    @Test
    fun `given an unknown language code when building its option then the code is used as the name`() {
        // Given/When
        val option = dsLanguageOption("xx-XX")

        // Then
        option shouldBe DsLanguageOption(code = "xx-XX", displayName = "xx-XX")
    }
}
