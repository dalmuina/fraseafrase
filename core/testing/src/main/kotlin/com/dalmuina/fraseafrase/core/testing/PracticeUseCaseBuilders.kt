package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogRepository
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.practice.GenerateSession
import com.dalmuina.fraseafrase.core.domain.practice.ObtainActiveBatch
import com.dalmuina.fraseafrase.core.domain.practice.PracticeRepository
import com.dalmuina.fraseafrase.core.domain.practice.RegenerateActiveBatchForLevel
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.settings.ObtainEffectiveSources
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterRepository
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.ComposeNextBatch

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
