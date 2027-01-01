package com.dalmuina.fraseafrase.core.domain.welcome

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainAvailableLanguages
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SelectActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SelectLanguageResult
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeWelcomeRepository
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

// Bienvenida inicial (spec: welcome)
class CompleteWelcomeTest {

    private val ptPt = LanguageTag("pt-PT")
    private val enGb = LanguageTag("en-GB")
    private val esEs = LanguageTag("es-ES")

    private fun useCase(settings: SettingsRepository, welcome: WelcomeRepository): CompleteWelcome {
        val catalog = FakeCatalogRepository.withCatalogs(
            mapOf(
                ptPt to CatalogLoadResult.Loaded(listOf(aCatalogPhrase(id = "a"))),
                enGb to CatalogLoadResult.Loaded(listOf(aCatalogPhrase(id = "b"))),
                esEs to CatalogLoadResult.Loaded(listOf(aCatalogPhrase(id = "c"))),
            ),
        )
        return CompleteWelcome(
            selectActiveLanguage = SelectActiveLanguage(
                ObtainAvailableLanguages(catalog),
                ObtainSourceLanguage(FakeDeviceLocaleProvider(esEs), catalog, DefaultSourceLocale(esEs)),
                settings,
            ),
            obtainUserSettings = ObtainUserSettings(settings),
            saveUserSettings = SaveUserSettings(settings),
            welcomeRepository = welcome,
        )
    }

    // Scenario: La primera tanda usa lo elegido
    @Test
    fun `given a chosen language and level when completing then they are saved and welcome is completed`() = runTest {
        // Given
        val settings = FakeSettingsRepository(defaultActiveTargetLocale = ptPt)
        val welcome = FakeWelcomeRepository()

        // When
        val result = useCase(settings, welcome)(enGb, CefrLevel.B1)

        // Then
        result shouldBe SelectLanguageResult.Selected
        settings.activeTargetLocale() shouldBe enGb
        settings.settings(enGb).cefrLevel shouldBe CefrLevel.B1
        welcome.completed.first() shouldBe true
    }

    // Scenario: Se conserva el tamaño de tanda
    @Test
    fun `given a stored batch size when completing then it is kept`() = runTest {
        // Given
        val settings = FakeSettingsRepository()
        settings.save(enGb, UserSettings(CefrLevel.A1, BatchSize(25)))

        // When
        useCase(settings, FakeWelcomeRepository())(enGb, CefrLevel.A2)

        // Then
        settings.settings(enGb) shouldBe UserSettings(CefrLevel.A2, BatchSize(25))
    }

    // Scenario: El idioma del dispositivo cambia durante la bienvenida
    @Test
    fun `given the source language chosen when completing then nothing is saved`() = runTest {
        // Given
        val settings = FakeSettingsRepository(defaultActiveTargetLocale = ptPt)
        val welcome = FakeWelcomeRepository()

        // When
        val result = useCase(settings, welcome)(esEs, CefrLevel.C1)

        // Then
        result shouldBe SelectLanguageResult.RejectedSourceLocale
        settings.activeTargetLocale() shouldBe ptPt
        settings.settings(esEs) shouldBe UserSettings.DEFAULT
        welcome.completed.first() shouldBe false
    }

    // Design D1: si falla el guardado, la bienvenida no se marca como completada
    @Test
    fun `given saving settings fails when completing then welcome is not completed`() = runTest {
        // Given
        val fake = FakeSettingsRepository(defaultActiveTargetLocale = ptPt)
        val failing = object : SettingsRepository by fake {
            override suspend fun save(targetLocale: LanguageTag, settings: UserSettings) {
                error("disk full")
            }
        }
        val welcome = FakeWelcomeRepository()

        // When
        shouldThrow<IllegalStateException> { useCase(failing, welcome)(enGb, CefrLevel.B1) }

        // Then
        welcome.completed.first() shouldBe false
    }
}
