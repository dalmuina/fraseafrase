package com.dalmuina.fraseafrase.core.domain.catalog

import com.dalmuina.fraseafrase.core.domain.purchases.PackId

/** Where a catalog phrase comes from (ADR-0033): the base catalog or a paid phrase pack. */
sealed interface PhraseSource {
    data object Base : PhraseSource

    data class Pack(val id: PackId) : PhraseSource
}
