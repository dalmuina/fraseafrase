package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * Purchase port: pack offers and purchases in the store.
 *
 * Error contract: no operation throws on expected errors (store down, no connection).
 * Those cases are returned as results: [OffersResult.PurchasesUnavailable], [PurchaseResult.Error]
 * or [PurchaseResult.PurchasesUnavailable].
 */
interface PurchaseRepository {
    /** Offers and prices of the given packs. */
    suspend fun offers(packIds: Set<PackId>): OffersResult

    /** Starts the purchase of the given packs and returns its result. */
    suspend fun purchase(packIds: Set<PackId>): PurchaseResult
}
