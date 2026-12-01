package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource

/**
 * One row of the source filter. [packName] is `null` for the base, whose label belongs to the UI.
 * [canDeactivate] is `false` only for the single effective source.
 */
data class SourceFilterOption(
    val source: PhraseSource,
    val packName: String?,
    val isActive: Boolean,
    val canDeactivate: Boolean,
)
