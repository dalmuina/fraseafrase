package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogRepository
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.DeviceLocaleProvider
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.settings.AppliedSettings
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainAvailableLanguages
import com.dalmuina.fraseafrase.core.domain.settings.ObtainEffectiveSources
import com.dalmuina.fraseafrase.core.domain.settings.ObtainSourceFilter
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SelectActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SetSourceActive
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterRepository
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.store.HasRegisteredPacks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Tests instrumentados de [SettingsRoute] (ADR-0007). Construye un [SettingsViewModel] real sobre fakes locales
 * de los puertos del dominio, sin Hilt: el `Route` admite sustituir su `viewModel` por defecto, así que no hace
 * falta el grafo de producción. No usa `:core:testing` porque es un módulo JVM puro (JUnit 5) que no se declara
 * como dependencia de `androidTest` (JUnit 4 instrumentado, ADR-0007/ADR-0014). Desde `remove-settings-save-button`
 * (design D3), no hay ninguna señal de un solo uso que observar: el autoguardado se comprueba leyendo el propio
 * repositorio de ajustes tras una acción, sin ninguna acción de salida adicional.
 */
class SettingsRouteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Scenario: Guardar persiste el nuevo nivel CEFR y N (spec: settings-screen, "Guardado de los ajustes editados")
    @Test
    fun givenCefrLevelChosen_whenDispatched_thenALaterReadReflectsItWithoutAnyExitAction() {
        // Given: ajustes con nivel CEFR A1 persistido, y la pantalla montada
        val repository = TestSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
        val viewModel = settingsViewModel(repository)
        composeTestRule.setLocalizedContent {
            SettingsRoute(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // When: el usuario elige el nivel B1, sin ninguna acción adicional
        viewModel.onAction(SettingsAction.SelectCefrLevel(CefrLevel.B1))

        // Then: una lectura posterior de los ajustes devuelve el nivel CEFR B1 de inmediato
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            runBlocking { repository.settings(LOCALE) }.cefrLevel == CefrLevel.B1
        }
        assertEquals(CefrLevel.B1, runBlocking { repository.settings(LOCALE) }.cefrLevel)
    }

    // Scenario: Elegir un idioma destino lo activa sin salir de ajustes (spec: settings-screen, "Elegir un
    // idioma destino lo activa de inmediato")
    @Test
    fun givenAvailableLanguages_whenSelectingAnotherOne_thenItIsActivatedImmediately() {
        // Given: pt-PT activo con en-GB también disponible, y la pantalla montada
        val repository = TestSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
        val viewModel = settingsViewModel(repository, availableTargetLocales = listOf(LOCALE, OTHER_LOCALE))
        composeTestRule.setLocalizedContent {
            SettingsRoute(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // When: el usuario elige en-GB en el desplegable, sin salir de la pantalla de ajustes
        viewModel.onAction(SettingsAction.SelectLanguage(OTHER_LOCALE))

        // Then: una lectura posterior del idioma destino activo devuelve en-GB
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            runBlocking { repository.activeTargetLocale() } == OTHER_LOCALE
        }
        assertEquals(OTHER_LOCALE, runBlocking { repository.activeTargetLocale() })
    }

    // Scenario: Con un paquete desbloqueado aparece la sección (spec: settings-screen), al volver a entrar
    @Test
    fun givenViewModelLoadedWithoutPacks_whenOneIsUnlockedAndRouteIsShown_thenTheSourcesSectionAppears() {
        // Given: el ViewModel ya cargado sin paquetes desbloqueados
        val entitlements = TestEntitlementRepository()
        val viewModel = settingsViewModel(
            TestSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20))),
            entitlements = entitlements,
            packs = listOf(Pack(PackId("p1"), "Viajes")),
        )
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            viewModel.uiState.value is SettingsUiState.Loaded
        }

        // When: se desbloquea p1 y el usuario entra en ajustes
        entitlements.entitlements.value = Entitlements(unlocked = setOf(PackId("p1")), pending = emptySet())
        composeTestRule.setLocalizedContent {
            SettingsRoute(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // Then: la sección muestra los interruptores de la base y de p1
        composeTestRule.onNodeWithTag("source_switch_base").assertExists()
        composeTestRule.onNodeWithTag("source_switch_p1").assertExists()
    }

    private fun settingsViewModel(
        repository: SettingsRepository,
        availableTargetLocales: List<LanguageTag> = listOf(LOCALE),
        entitlements: EntitlementRepository = TestEntitlementRepository(),
        packs: List<Pack> = emptyList(),
    ): SettingsViewModel {
        val catalogRepository = TestCatalogRepository(availableTargetLocales)
        val obtainAvailableLanguages = ObtainAvailableLanguages(catalogRepository)
        val obtainSourceLanguage = ObtainSourceLanguage(
            object : DeviceLocaleProvider {
                override fun preferred(): List<LanguageTag> = listOf(LanguageTag("es-ES"))
            },
            catalogRepository,
            DefaultSourceLocale(LanguageTag("es-ES")),
        )
        val obtainUnlockedSources = ObtainUnlockedSources(entitlements)
        val sourceFilterRepository = TestSourceFilterRepository()
        val obtainEffectiveSources = ObtainEffectiveSources(obtainUnlockedSources, sourceFilterRepository)
        return SettingsViewModel(
            userSettings = UserSettingsUseCases(ObtainUserSettings(repository), SaveUserSettings(repository)),
            obtainActiveLanguage = ObtainActiveLanguage(repository, obtainSourceLanguage, catalogRepository),
            obtainAvailableLanguages = obtainAvailableLanguages,
            selectActiveLanguage = SelectActiveLanguage(obtainAvailableLanguages, obtainSourceLanguage, repository),
            obtainSourceLanguage = obtainSourceLanguage,
            sourceFilter = SourceFilterUseCases(
                ObtainSourceFilter(TestPackRepository(packs), obtainUnlockedSources, obtainEffectiveSources),
                SetSourceActive(sourceFilterRepository, obtainEffectiveSources),
                HasRegisteredPacks(TestPackRepository(packs)),
            ),
        )
    }

    /**
     * Fake local de [SettingsRepository]: devuelve los ajustes configurados por idioma destino y recuerda el
     * idioma destino activo y los últimos guardados. [appliedSettings]/[recordAppliedSettings] no se ejercitan
     * en este test (no entra en práctica), así que devuelven/ignoran sin más.
     */
    private class TestSettingsRepository(initial: UserSettings) : SettingsRepository {
        private val settingsByLocale = mutableMapOf(LOCALE to initial)
        private var activeTargetLocale: LanguageTag = LOCALE

        override suspend fun settings(targetLocale: LanguageTag): UserSettings =
            settingsByLocale[targetLocale] ?: UserSettings.DEFAULT

        override suspend fun save(targetLocale: LanguageTag, settings: UserSettings) {
            settingsByLocale[targetLocale] = settings
        }

        override suspend fun activeTargetLocale(): LanguageTag = activeTargetLocale

        override suspend fun setActiveTargetLocale(targetLocale: LanguageTag) {
            activeTargetLocale = targetLocale
        }

        override suspend fun appliedSettings(targetLocale: LanguageTag): AppliedSettings? = null

        override suspend fun recordAppliedSettings(targetLocale: LanguageTag, applied: AppliedSettings) = Unit
    }

    /** Fake local de [CatalogRepository]: solo expone los idiomas destino disponibles configurados, sin frases. */
    private class TestCatalogRepository(private val targetLocales: List<LanguageTag>) : CatalogRepository {
        override suspend fun availableTargetLocales(): List<LanguageTag> = targetLocales

        override suspend fun phrases(targetLocale: LanguageTag, sourceLocale: LanguageTag): CatalogLoadResult =
            CatalogLoadResult.Loaded(emptyList())
    }

    /** Fakes locales del filtro de fuentes: por defecto sin paquetes desbloqueados, y sin exclusiones. */
    private class TestEntitlementRepository : EntitlementRepository {
        override val entitlements = MutableStateFlow(Entitlements.NONE)

        override suspend fun refresh() = Unit
    }

    private class TestPackRepository(private val registeredPacks: List<Pack>) : PackRepository {
        override suspend fun packs(): List<Pack> = registeredPacks
    }

    private class TestSourceFilterRepository : SourceFilterRepository {
        override suspend fun excludedSources(): Set<PhraseSource> = emptySet()

        override suspend fun saveExcludedSources(sources: Set<PhraseSource>) = Unit
    }

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 5_000L
        val LOCALE = LanguageTag("pt-PT")
        val OTHER_LOCALE = LanguageTag("en-GB")
    }
}
