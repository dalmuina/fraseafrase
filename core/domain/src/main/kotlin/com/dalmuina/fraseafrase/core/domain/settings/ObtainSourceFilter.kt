package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.ObtainUnlockedSources
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import javax.inject.Inject

/**
 * The options of the source filter: the base first, then every unlocked pack in registry order. Pending,
 * locked and unregistered packs are not offered (spec `phrase-sources`).
 */
class ObtainSourceFilter @Inject constructor(
    private val packRepository: PackRepository,
    private val obtainUnlockedSources: ObtainUnlockedSources,
    private val obtainEffectiveSources: ObtainEffectiveSources,
) {

    suspend operator fun invoke(): List<SourceFilterOption> {
        val unlocked = obtainUnlockedSources()
        val effective = obtainEffectiveSources()
        val packs = packRepository.packs()
            .map { PhraseSource.Pack(it.id) to it.name }
            .filter { (source, _) -> source in unlocked }
        return (listOf(PhraseSource.Base to null) + packs).map { (source, packName) ->
            val isActive = source in effective
            SourceFilterOption(source, packName, isActive, canDeactivate = !(isActive && effective.size == 1))
        }
    }
}
