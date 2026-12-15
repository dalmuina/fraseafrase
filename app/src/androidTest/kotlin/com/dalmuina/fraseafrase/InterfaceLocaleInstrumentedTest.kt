package com.dalmuina.fraseafrase

import android.content.Context
import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import com.dalmuina.fraseafrase.core.data.catalog.AssetPackDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import com.dalmuina.fraseafrase.feature.progress.R as ProgressR

// Scenarios from spec interface-localization (design D8).
class InterfaceLocaleInstrumentedTest {

    // Scenario: Plural con un idioma de dispositivo sin traducción
    @Test
    fun givenJapaneseAsOnlyLanguage_whenFormattingOnePhrase_thenEnglishSingularIsUsed() {
        // Given
        val context = contextWithLocale("ja-JP").withTranslatedLocale()

        // When
        val text = context.resources.getQuantityString(ProgressR.plurals.progress_phrases_count_format, 1, 1)

        // Then
        assertEquals("1 phrase", text)
    }

    // Scenario: Idioma sin traducción (only the language changes, the rest of the device settings stay)
    @Test
    fun givenLargeFontAndDarkMode_whenApplyingTheLanguageOverride_thenOnlyTheLanguageChanges() {
        // Given
        val device = Configuration(InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration)
        device.setLocale(Locale.forLanguageTag("ja-JP"))
        device.fontScale = LARGE_FONT_SCALE
        device.uiMode = Configuration.UI_MODE_TYPE_NORMAL or Configuration.UI_MODE_NIGHT_YES

        // When
        val languageTag = checkNotNull(forcedLanguageTag(listOf("ja-JP")))
        val result = Configuration(device).apply { updateFrom(languageOverrideConfiguration(languageTag)) }

        // Then
        assertEquals(LARGE_FONT_SCALE, result.fontScale)
        assertEquals(device.uiMode, result.uiMode)
        assertEquals("en-GB", result.locales.toLanguageTags())
        assertEquals(android.view.View.LAYOUT_DIRECTION_LTR, result.layoutDirection)
    }

    // Scenario: Nombre del paquete en el idioma de la interfaz
    @Test
    fun givenEnglishInterface_whenReadingPacks_thenTravelPackIsNamedTravel() {
        // Given
        val source = AssetPackDataSource(contextWithLocale("en-US"), Dispatchers.Unconfined)

        // When
        val names = runBlocking { source.packs() }.associate { it.id.value to it.name }

        // Then
        assertEquals("Travel", names["travel"])
    }

    private fun contextWithLocale(languageTag: String): Context {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(targetContext.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(languageTag))
        return targetContext.createConfigurationContext(configuration)
    }

    private companion object {
        const val LARGE_FONT_SCALE = 1.5f
    }
}
