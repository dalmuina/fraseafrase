package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogRepository
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.practice.AnswerPhrase
import com.dalmuina.fraseafrase.core.domain.practice.GenerateSession
import com.dalmuina.fraseafrase.core.domain.practice.ObtainActiveBatch
import com.dalmuina.fraseafrase.core.domain.practice.PracticeRepository
import com.dalmuina.fraseafrase.core.domain.practice.RegenerateActiveBatchForLevel
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.reminder.PracticeDayRepository
import com.dalmuina.fraseafrase.core.domain.settings.ObtainEffectiveSources
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterRepository
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.ComposeNextBatch
import com.dalmuina.fraseafrase.core.domain.time.Clock
import java.time.ZonedDateTime

/** Builds [GenerateSession]; by default no pack is unlocked and no source is excluded. */
fun aGenerateSession(
    practiceRepository: PracticeRepository,
    catalogRepository: CatalogRepository,
    settingsRepository: SettingsRepository = FakeSettingsRepository(),
    entitlementRepository: EntitlementRepository = FakeEntitlementRepository(),
    sourceFilterRepository: SourceFilterRepository = FakeSourceFilterRepository(),
): GenerateSession = GenerateSession(
    practiceRepository = practiceRepository,
    composeNextBatch = ComposeNextBatch(),
    obtainUnlockedCatalogPhrases = anObtainUnlockedCatalogPhrases(catalogRepository, entitlementRepository),
    settingsRepository = settingsRepository,
    obtainEffectiveSources = anObtainEffectiveSources(entitlementRepository, sourceFilterRepository),
)

/** Builds [AnswerPhrase]; by default no practice day is stored and the clock is fixed. */
fun anAnswerPhrase(
    practiceRepository: PracticeRepository,
    practiceDayRepository: PracticeDayRepository = FakePracticeDayRepository(),
    clock: Clock = FakeClock(ZonedDateTime.parse("2027-01-10T12:00:00Z")),
): AnswerPhrase = AnswerPhrase(practiceRepository, practiceDayRepository, clock)

/** Builds [ObtainActiveBatch]; by default no pack is unlocked and no source is excluded. */
fun anObtainActiveBatch(
    practiceRepository: PracticeRepository,
    catalogRepository: CatalogRepository,
    settingsRepository: SettingsRepository = FakeSettingsRepository(),
    entitlementRepository: EntitlementRepository = FakeEntitlementRepository(),
    sourceFilterRepository: SourceFilterRepository = FakeSourceFilterRepository(),
): ObtainActiveBatch = ObtainActiveBatch(
    settingsRepository = settingsRepository,
    practiceRepository = practiceRepository,
    regenerateActiveBatchForLevel = RegenerateActiveBatchForLevel(
        practiceRepository = practiceRepository,
        composeNextBatch = ComposeNextBatch(),
        obtainUnlockedCatalogPhrases = anObtainUnlockedCatalogPhrases(catalogRepository, entitlementRepository),
    ),
    obtainEffectiveSources = anObtainEffectiveSources(entitlementRepository, sourceFilterRepository),
)

private fun anObtainEffectiveSources(
    entitlementRepository: EntitlementRepository,
    sourceFilterRepository: SourceFilterRepository,
) = ObtainEffectiveSources(ObtainUnlockedSources(entitlementRepository), sourceFilterRepository)
