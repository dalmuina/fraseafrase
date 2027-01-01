package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.reminder.ObtainStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.SaveStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.ScheduleStudyReminder
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainAvailableLanguages
import com.dalmuina.fraseafrase.core.domain.settings.ObtainEffectiveSources
import com.dalmuina.fraseafrase.core.domain.settings.ObtainSourceFilter
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SelectActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SetSourceActive
import com.dalmuina.fraseafrase.core.domain.store.HasRegisteredPacks
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeClock
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakeReminderScheduler
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import java.time.ZonedDateTime

/**
 * ViewModel con los casos de uso reales sobre los fakes de `:core:testing`. Ningún caso de uso se mockea: son
 * clases concretas y su lógica forma parte de lo que se verifica. [availableTargetLocales] configura los
 * idiomas destino disponibles (por defecto, solo [FakeSettingsRepository.DEFAULT_LOCALE]), cada uno con el
 * catálogo vacío. Desde `remove-settings-save-button` (design D3), el `ViewModel` ya no orquesta ninguna
 * recomposición de la tanda activa: eso ocurre al obtener la tanda activa (`practice-persistence`), no aquí.
 */
internal fun settingsViewModel(
    repository: FakeSettingsRepository,
    availableTargetLocales: List<LanguageTag> = listOf(FakeSettingsRepository.DEFAULT_LOCALE),
    deviceLocale: FakeDeviceLocaleProvider = FakeDeviceLocaleProvider(LanguageTag("es-ES")),
    sources: SourceFakes = SourceFakes(),
    reminders: ReminderFakes = ReminderFakes(),
): SettingsViewModel {
    val catalogRepository = FakeCatalogRepository.withCatalogs(
        availableTargetLocales.associateWith { CatalogLoadResult.Loaded(emptyList()) },
    )
    val obtainAvailableLanguages = ObtainAvailableLanguages(catalogRepository)
    val obtainSourceLanguage = ObtainSourceLanguage(
        deviceLocale,
        catalogRepository,
        DefaultSourceLocale(LanguageTag("es-ES")),
    )
    val obtainUnlockedSources = ObtainUnlockedSources(sources.entitlements)
    val obtainEffectiveSources = ObtainEffectiveSources(obtainUnlockedSources, sources.filter)
    return SettingsViewModel(
        userSettings = UserSettingsUseCases(
            ObtainUserSettings(repository),
            SaveUserSettings(repository),
            ObtainStudyReminder(reminders.repository, reminders.notifier),
            SaveStudyReminder(
                reminders.repository,
                ScheduleStudyReminder(
                    reminders.repository,
                    FakeReminderScheduler(),
                    FakeClock(ZonedDateTime.parse("2027-01-01T10:00:00Z")),
                ),
            ),
        ),
        obtainActiveLanguage = ObtainActiveLanguage(repository, obtainSourceLanguage, catalogRepository),
        obtainAvailableLanguages = obtainAvailableLanguages,
        selectActiveLanguage = SelectActiveLanguage(obtainAvailableLanguages, obtainSourceLanguage, repository),
        obtainSourceLanguage = obtainSourceLanguage,
        sourceFilter = SourceFilterUseCases(
            ObtainSourceFilter(sources.packs, obtainUnlockedSources, obtainEffectiveSources),
            SetSourceActive(sources.filter, obtainEffectiveSources),
            HasRegisteredPacks(sources.packs),
        ),
    )
}
