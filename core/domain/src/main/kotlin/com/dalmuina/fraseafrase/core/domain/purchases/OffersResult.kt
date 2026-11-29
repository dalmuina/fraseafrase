package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * Result of querying pack offers.
 */
sealed interface OffersResult {
    data class Available(val offers: List<PackOffer>) : OffersResult

    /** The store cannot be queried (no connection, service down or unavailable on the device). */
    data object PurchasesUnavailable : OffersResult
}
