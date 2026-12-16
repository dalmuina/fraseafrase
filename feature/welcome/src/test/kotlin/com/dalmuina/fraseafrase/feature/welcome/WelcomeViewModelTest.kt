package com.dalmuina.fraseafrase.feature.welcome

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainAvailableLanguages
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SelectActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.welcome.CompleteWelcome
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeWelcomeRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class WelcomeViewModelTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension()

    private val german = LanguageTag("de-DE")
    private val spanish = LanguageTag("es-ES")
    private val british = LanguageTag("en-GB")
    private val portuguese = LanguageTag("pt-PT")

    private val settings = CountingSettingsRepository(FakeSettingsRepository(defaultActiveTargetLocale = german))
    private val welcome = FakeWelcomeRepository()
    private val device = FakeDeviceLocaleProvider(spanish)

    private fun viewModel(locales: List<LanguageTag> = listOf(german, spanish, portuguese)): WelcomeViewModel {
        val catalog = FakeCatalogRepository.withCatalogs(
            locales.associateWith { CatalogLoadResult.Loaded(emptyList()) },
        )
        val obtainAvailableLanguages = ObtainAvailableLanguages(catalog)
        val obtainSourceLanguage = ObtainSourceLanguage(device, catalog, DefaultSourceLocale(spanish))
        val obtainUserSettings = ObtainUserSettings(settings)
        return WelcomeViewModel(
            obtainAvailableLanguages = obtainAvailableLanguages,
            obtainSourceLanguage = obtainSourceLanguage,
            obtainUserSettings = obtainUserSettings,
            completeWelcome = CompleteWelcome(
                SelectActiveLanguage(obtainAvailableLanguages, obtainSourceLanguage, settings),
                obtainUserSettings,
                SaveUserSettings(settings),
                welcome,
            ),
        )
    }

    private val WelcomeViewModel.page: WelcomePage get() = uiState.value.page

    private val WelcomeViewModel.choice: WelcomeChoiceUiState.Ready
        get() = uiState.value.choice.shouldBeInstanceOf<WelcomeChoiceUiState.Ready>()

    private fun WelcomeViewModel.act(vararg actions: WelcomeAction) = actions.forEach(::onAction)

    // Spec welcome: "Avanzar".
    @Test
    fun `given the first page when pressing next twice then it goes through level up to choose`() {
        val viewModel = viewModel()
        viewModel.page shouldBe WelcomePage.Translate

        viewModel.act(WelcomeAction.Next)
        viewModel.page shouldBe WelcomePage.LevelUp
        viewModel.act(WelcomeAction.Next)

        viewModel.page shouldBe WelcomePage.Choose
    }

    // Spec welcome: "Saltar la explicación".
    @Test
    fun `given the first page when skipping then it shows the choice page without completing`() = runTest {
        val viewModel = viewModel()

        viewModel.act(WelcomeAction.Skip)

        viewModel.page shouldBe WelcomePage.Choose
        welcome.completed.first() shouldBe false
    }

    // Spec welcome: "Volver desde la segunda página".
    @Test
    fun `given the second page when going back then it shows the first page`() {
        val viewModel = viewModel()
        viewModel.act(WelcomeAction.Next)

        viewModel.act(WelcomeAction.Back)

        viewModel.page shouldBe WelcomePage.Translate
    }

    // Spec welcome: "Volver desde la elección tras saltar".
    @Test
    fun `given the choice page reached by skipping when going back then it shows the second page`() {
        val viewModel = viewModel()
        viewModel.act(WelcomeAction.Skip)

        viewModel.act(WelcomeAction.Back)

        viewModel.page shouldBe WelcomePage.LevelUp
    }

    // Spec welcome: "Cerrar la app a medias".
    @Test
    fun `given a language chosen without starting when reopening then it starts at the first page`() = runTest {
        viewModel().act(WelcomeAction.Skip, WelcomeAction.SelectLanguage(portuguese))

        val reopened = viewModel()

        reopened.page shouldBe WelcomePage.Translate
        welcome.completed.first() shouldBe false
    }

    // Spec welcome: "Sin idioma preseleccionado".
    @Test
    fun `given spanish as source language when loading then the other languages are offered and none is chosen`() {
        val viewModel = viewModel()

        viewModel.choice.availableTargetLocales shouldContainExactlyInAnyOrder listOf(german, portuguese)
        viewModel.choice.selectedTargetLocale shouldBe null
        viewModel.choice.canStart shouldBe false
    }

    // Spec welcome: "Usuario con un idioma destino guardado".
    @Test
    fun `given a saved active target language when loading then no language is chosen`() = runTest {
        settings.setActiveTargetLocale(portuguese)

        val viewModel = viewModel()

        viewModel.choice.selectedTargetLocale shouldBe null
        viewModel.choice.canStart shouldBe false
    }

    // Spec welcome: "Elegir un idioma activa Empezar".
    @Test
    fun `given no chosen language when choosing one then it is selected and start is enabled`() {
        val viewModel = viewModel()

        viewModel.act(WelcomeAction.SelectLanguage(portuguese))

        viewModel.choice.selectedTargetLocale shouldBe portuguese
        viewModel.choice.canStart shouldBe true
    }

    // Spec welcome: "Nivel inicial de un idioma sin ajustes".
    @Test
    fun `given a language without settings when choosing it then the level is A1`() {
        val viewModel = viewModel()

        viewModel.act(WelcomeAction.SelectLanguage(portuguese))

        viewModel.choice.cefrLevel shouldBe CefrLevel.A1
    }

    // Spec welcome: "Nivel guardado de un idioma".
    @Test
    fun `given a saved level for a language when switching to it then its level is marked`() = runTest {
        settings.save(british, UserSettings(CefrLevel.B1, BatchSize(20)))
        val viewModel = viewModel(locales = listOf(british, spanish, portuguese))
        viewModel.act(WelcomeAction.SelectLanguage(portuguese))

        viewModel.act(WelcomeAction.SelectLanguage(british))

        viewModel.choice.selectedTargetLocale shouldBe british
        viewModel.choice.cefrLevel shouldBe CefrLevel.B1
    }

    // Spec welcome: "Cambiar el nivel".
    @Test
    fun `given a chosen language when choosing another level then that level is marked`() {
        val viewModel = viewModel()
        viewModel.act(WelcomeAction.SelectLanguage(portuguese))

        viewModel.act(WelcomeAction.SelectCefrLevel(CefrLevel.A2))

        viewModel.choice.cefrLevel shouldBe CefrLevel.A2
    }

    // Spec welcome: "La primera tanda usa lo elegido".
    @Test
    fun `given a chosen language and level when starting then they are saved and it is completed`() = runTest {
        val viewModel = viewModel()
        viewModel.act(WelcomeAction.SelectLanguage(portuguese), WelcomeAction.SelectCefrLevel(CefrLevel.A2))

        viewModel.act(WelcomeAction.Start)

        settings.activeTargetLocale() shouldBe portuguese
        settings.settings(portuguese) shouldBe UserSettings(CefrLevel.A2, BatchSize(20))
        welcome.completed.first() shouldBe true
    }

    // Spec welcome: "Nada se guarda antes de Empezar".
    @Test
    fun `given a language and level chosen when start is not pressed then nothing is saved`() = runTest {
        val viewModel = viewModel()

        viewModel.act(WelcomeAction.SelectLanguage(portuguese), WelcomeAction.SelectCefrLevel(CefrLevel.B1))

        settings.activeTargetLocale() shouldBe german
        settings.settings(portuguese) shouldBe UserSettings.DEFAULT
        settings.saveCount shouldBe 0
        welcome.completed.first() shouldBe false
    }

    // Spec welcome: "Pulsar Empezar dos veces".
    @Test
    fun `given a chosen language when pressing start twice then the choice is saved once`() {
        val viewModel = viewModel()
        viewModel.act(WelcomeAction.SelectLanguage(portuguese))

        viewModel.act(WelcomeAction.Start, WelcomeAction.Start)

        settings.saveCount shouldBe 1
        viewModel.choice.canStart shouldBe false
    }

    // Spec welcome: "El idioma del dispositivo cambia durante la bienvenida".
    @Test
    fun `given the chosen language became the source when starting then options are reloaded unchosen`() = runTest {
        val viewModel = viewModel()
        viewModel.act(WelcomeAction.Skip, WelcomeAction.SelectLanguage(portuguese))
        device.locale = portuguese

        viewModel.act(WelcomeAction.Start)

        viewModel.page shouldBe WelcomePage.Choose
        viewModel.choice.availableTargetLocales shouldContainExactlyInAnyOrder listOf(german, spanish)
        viewModel.choice.selectedTargetLocale shouldBe null
        viewModel.choice.canStart shouldBe false
        settings.activeTargetLocale() shouldBe german
        settings.saveCount shouldBe 0
        welcome.completed.first() shouldBe false
    }

    /** Counts the saves so that a repeated or premature one can be detected. */
    private class CountingSettingsRepository(
        private val delegate: FakeSettingsRepository,
    ) : SettingsRepository by delegate {

        var saveCount = 0
            private set

        override suspend fun save(targetLocale: LanguageTag, settings: UserSettings) {
            saveCount++
            delegate.save(targetLocale, settings)
        }
    }
}
