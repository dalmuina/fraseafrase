package com.dalmuina.fraseafrase.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.dalmuina.fraseafrase.core.domain.reminder.ObtainStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderNotifier
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderScheduler
import com.dalmuina.fraseafrase.core.domain.reminder.SaveStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.ScheduleStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository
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
import com.dalmuina.fraseafrase.core.domain.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime
import java.time.ZonedDateTime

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

    // Scenario: Activar pide el permiso (spec: settings-screen)
    @Test
    fun givenADisabledReminder_whenTurningItOn_thenTheNotificationPermissionIsRequestedOnce() {
        // Given: Android 13 o superior y el recordatorio desactivado
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        val registry = TestActivityResultRegistry()
        showRoute(reminderViewModel(StudyReminder.DEFAULT), registry)

        // When: el usuario activa el interruptor
        composeTestRule.onNodeWithTag("settings-reminder-switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Then: se pide el permiso de notificaciones una sola vez
        assertEquals(listOf<Any?>(Manifest.permission.POST_NOTIFICATIONS), registry.launches)
    }

    // Scenario: Abrir Ajustes no pide el permiso (spec: settings-screen)
    @Test
    fun givenAnEnabledReminder_whenOpeningTheScreen_thenThePermissionIsNotRequested() {
        // Given: el recordatorio activado, sin permiso
        val registry = TestActivityResultRegistry()

        // When: el usuario abre la pantalla de ajustes
        showRoute(reminderViewModel(ENABLED_REMINDER, TestReminderNotifier(allowed = false)), registry)

        // Then: no se pide el permiso
        composeTestRule.onNodeWithTag("settings-reminder-switch").assertIsOn()
        assertEquals(emptyList<Any?>(), registry.launches)
    }

    // Scenario: Permiso denegado (spec: settings-screen)
    @Test
    fun givenThePermissionRequest_whenItIsDenied_thenTheReminderStaysOnAndTheWarningAppears() {
        // Given: la petición del permiso abierta al activar el recordatorio
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        val registry = TestActivityResultRegistry()
        showRoute(reminderViewModel(StudyReminder.DEFAULT, TestReminderNotifier(allowed = false)), registry)
        composeTestRule.onNodeWithTag("settings-reminder-switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // When: el usuario lo deniega
        composeTestRule.runOnUiThread { registry.answer(false) }
        composeTestRule.waitForIdle()

        // Then: el interruptor sigue activado y aparece el aviso
        composeTestRule.onNodeWithTag("settings-reminder-switch").assertIsOn()
        composeTestRule.onNodeWithTag("settings-reminder-blocked").assertExists()
    }

    // Scenario: Volver con las notificaciones permitidas (spec: settings-screen)
    @Test
    fun givenTheWarning_whenNotificationsAreAllowedAndTheUserReturns_thenItGoesAway() {
        // Given: la tarjeta con el aviso
        val notifier = TestReminderNotifier(allowed = false)
        val lifecycleOwner = TestLifecycleOwner()
        showRoute(reminderViewModel(ENABLED_REMINDER, notifier), TestActivityResultRegistry(), lifecycleOwner)
        composeTestRule.onNodeWithTag("settings-reminder-blocked").assertExists()

        // When: el usuario permite las notificaciones en los ajustes del sistema y vuelve a la app
        composeTestRule.runOnUiThread { lifecycleOwner.handle(Lifecycle.Event.ON_PAUSE) }
        notifier.allowed = true
        composeTestRule.runOnUiThread { lifecycleOwner.handle(Lifecycle.Event.ON_RESUME) }
        composeTestRule.waitForIdle()

        // Then: el aviso desaparece y el recordatorio sigue activado
        composeTestRule.onAllNodesWithTag("settings-reminder-blocked").assertCountEquals(0)
        composeTestRule.onNodeWithTag("settings-reminder-switch").assertIsOn()
    }

    private fun reminderViewModel(
        reminder: StudyReminder,
        notifier: ReminderNotifier = TestReminderNotifier(),
    ): SettingsViewModel = settingsViewModel(
        TestSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20))),
        reminders = TestReminders(TestStudyReminderRepository(reminder), notifier),
    )

    private fun showRoute(
        viewModel: SettingsViewModel,
        registry: ActivityResultRegistry,
        lifecycleOwner: TestLifecycleOwner = TestLifecycleOwner(),
    ) {
        composeTestRule.runOnUiThread { lifecycleOwner.handle(Lifecycle.Event.ON_RESUME) }
        val registryOwner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }
        composeTestRule.setLocalizedContent {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides registryOwner,
                LocalLifecycleOwner provides lifecycleOwner,
            ) {
                SettingsRoute(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
    }

    /** Records the permission requests and lets the test answer the last one. */
    private class TestActivityResultRegistry : ActivityResultRegistry() {
        val launches = mutableListOf<Any?>()
        private var lastRequestCode = 0

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            lastRequestCode = requestCode
            launches += input
        }

        fun answer(granted: Boolean) {
            dispatchResult(lastRequestCode, granted)
        }
    }

    private class TestLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry

        fun handle(event: Lifecycle.Event) = registry.handleLifecycleEvent(event)
    }

    private fun settingsViewModel(
        repository: SettingsRepository,
        availableTargetLocales: List<LanguageTag> = listOf(LOCALE),
        entitlements: EntitlementRepository = TestEntitlementRepository(),
        packs: List<Pack> = emptyList(),
        reminders: TestReminders = TestReminders(),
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
            userSettings = UserSettingsUseCases(
                ObtainUserSettings(repository),
                SaveUserSettings(repository),
                ObtainStudyReminder(reminders.repository, reminders.notifier),
                SaveStudyReminder(
                    reminders.repository,
                    ScheduleStudyReminder(reminders.repository, TestReminderScheduler(), TestClock()),
                ),
            ),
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

    private class TestReminders(
        val repository: StudyReminderRepository = TestStudyReminderRepository(),
        val notifier: ReminderNotifier = TestReminderNotifier(),
    )

    private class TestStudyReminderRepository(initial: StudyReminder = StudyReminder.DEFAULT) :
        StudyReminderRepository {
        private var stored = initial

        override suspend fun reminder(): StudyReminder = stored

        override suspend fun save(reminder: StudyReminder) {
            stored = reminder
        }
    }

    private class TestReminderNotifier(var allowed: Boolean = true) : ReminderNotifier {
        override fun canNotify(): Boolean = allowed

        override fun notify(targetLocale: LanguageTag) = Unit
    }

    private class TestReminderScheduler : ReminderScheduler {
        override fun schedule(at: ZonedDateTime) = Unit

        override fun cancel() = Unit
    }

    private class TestClock : Clock {
        override fun now(): ZonedDateTime = ZonedDateTime.parse("2027-01-01T10:00:00Z")
    }

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 5_000L
        val ENABLED_REMINDER = StudyReminder(enabled = true, time = LocalTime.of(20, 0))
        val LOCALE = LanguageTag("pt-PT")
        val OTHER_LOCALE = LanguageTag("en-GB")
    }
}
