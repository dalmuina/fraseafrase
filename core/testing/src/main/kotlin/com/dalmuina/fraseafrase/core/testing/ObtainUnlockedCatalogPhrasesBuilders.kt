package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogRepository
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedCatalogPhrases
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository

/** Builds [ObtainUnlockedCatalogPhrases]; by default no pack is unlocked, so only the base is available. */
fun anObtainUnlockedCatalogPhrases(
    catalogRepository: CatalogRepository,
    entitlementRepository: EntitlementRepository = FakeEntitlementRepository(),
    deviceLocale: LanguageTag = LanguageTag("es-ES"),
): ObtainUnlockedCatalogPhrases = ObtainUnlockedCatalogPhrases(
    obtainCatalogPhrases = anObtainCatalogPhrases(catalogRepository, deviceLocale),
    obtainUnlockedSources = ObtainUnlockedSources(entitlementRepository),
)
