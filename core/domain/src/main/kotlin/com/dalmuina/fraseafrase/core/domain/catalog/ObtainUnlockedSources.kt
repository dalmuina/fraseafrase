package com.dalmuina.fraseafrase.core.domain.catalog

import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** The unlocked sources: the base, always, plus every pack unlocked in the entitlements. Pending packs are not. */
class ObtainUnlockedSources @Inject constructor(
    private val entitlementRepository: EntitlementRepository,
) {

    suspend operator fun invoke(): Set<PhraseSource> {
        val packs = entitlementRepository.entitlements.first().unlocked.map(PhraseSource::Pack)
        return setOf<PhraseSource>(PhraseSource.Base) + packs
    }
}
