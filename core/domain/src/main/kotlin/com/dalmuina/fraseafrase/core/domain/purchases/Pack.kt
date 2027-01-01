package com.dalmuina.fraseafrase.core.domain.purchases

import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId

/**
 * Paid phrase pack as listed in the registry, with its display name and description already resolved.
 * [sampleIds] are the catalog phrases shown as a preview of the pack, in display order.
 */
data class Pack(
    val id: PackId,
    val name: String,
    val description: String = "",
    val sampleIds: List<PhraseId> = emptyList(),
)
