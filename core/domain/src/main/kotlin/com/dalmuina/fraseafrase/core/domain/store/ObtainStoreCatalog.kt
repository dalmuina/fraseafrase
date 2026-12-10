package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainCatalogPhrasesForActiveLanguage
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Builds the store catalog: every registered pack with its status according to the entitlements and offers.
 * An unlocked pack wins over a pending one, and both over any offer.
 * Offers and samples are resolved once per collection; every entitlement change emits a new catalog.
 * Samples missing from the catalog are omitted, and a catalog that fails to load leaves every pack without them.
 */
class ObtainStoreCatalog @Inject constructor(
    private val packRepository: PackRepository,
    private val purchaseRepository: PurchaseRepository,
    private val entitlementRepository: EntitlementRepository,
    private val obtainActiveLanguage: ObtainActiveLanguage,
    private val obtainCatalogPhrases: ObtainCatalogPhrasesForActiveLanguage,
) {

    operator fun invoke(): Flow<StoreCatalog> = flow {
        val packs = packRepository.packs()
        val offers = offersOf(packs)
        val samples = samplesOf(packs)
        emitAll(entitlementRepository.entitlements.map { build(packs, offers, samples, it) })
    }

    private suspend fun offersOf(packs: List<Pack>): OffersResult =
        if (packs.isEmpty()) {
            OffersResult.Available(emptyList())
        } else {
            purchaseRepository.offers(packs.map { it.id }.toSet())
        }

    private suspend fun samplesOf(packs: List<Pack>): Map<PackId, List<PackSample>> {
        val phrases = when (val result = obtainCatalogPhrases(obtainActiveLanguage())) {
            is CatalogLoadResult.Loaded -> result.phrases.associateBy { it.id }
            is CatalogLoadResult.Failed -> emptyMap()
        }
        return packs.associate { pack ->
            pack.id to pack.sampleIds.mapNotNull { id ->
                phrases[id]?.let { PackSample(it.level, it.displayedTarget, it.source) }
            }
        }
    }

    private fun build(
        packs: List<Pack>,
        offers: OffersResult,
        samples: Map<PackId, List<PackSample>>,
        entitlements: Entitlements,
    ): StoreCatalog {
        val prices = when (offers) {
            is OffersResult.Available -> offers.offers.associate { it.packId to it.price }
            OffersResult.PurchasesUnavailable -> emptyMap()
        }
        return StoreCatalog(
            packs = packs.map { pack ->
                StorePack(
                    id = pack.id,
                    name = pack.name,
                    description = pack.description,
                    samples = samples[pack.id].orEmpty(),
                    status = statusOf(pack.id, entitlements, prices),
                )
            },
            purchasesAvailable = offers is OffersResult.Available,
        )
    }

    private fun statusOf(id: PackId, entitlements: Entitlements, prices: Map<PackId, Price>): StorePackStatus =
        when (id) {
            in entitlements.unlocked -> StorePackStatus.Owned
            in entitlements.pending -> StorePackStatus.Pending
            else -> prices[id]?.let(StorePackStatus::ForSale) ?: StorePackStatus.NotForSale
        }
}
