package com.dalmuina.fraseafrase.core.platform.reminder

import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import io.kotest.matchers.shouldBe
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class NativeLanguageNameTest {

    // Scenario: Idioma destino e idioma de la interfaz
    @ParameterizedTest
    @CsvSource(
        "es-ES, Español",
        "en-GB, English",
        "pt-PT, Português",
        "fr-FR, Français",
        "de-DE, Deutsch",
        "it-IT, Italiano",
        "ru-RU, Русский",
    )
    fun `given a catalog language when its native name is asked then it is written in that language`(
        tag: String,
        expected: String,
    ) {
        // When
        val result = nativeLanguageName(LanguageTag(tag))

        // Then
        result shouldBe expected
    }
}
