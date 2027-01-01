package com.dalmuina.fraseafrase.core.domain.settings

/** Outcome of [SetSourceActive]. */
sealed interface SetSourceResult {
    data object Applied : SetSourceResult

    /** The source is the only effective one, so the filter was left unchanged. */
    data object RejectedLastActiveSource : SetSourceResult
}
