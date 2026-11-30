package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * Result of attempting to buy one or more packs.
 */
sealed interface PurchaseResult {
    data class Completed(val packIds: Set<PackId>) : PurchaseResult
    data class Pending(val packIds: Set<PackId>) : PurchaseResult
    data object Cancelled : PurchaseResult
    data object AlreadyOwned : PurchaseResult
    data object Error : PurchaseResult
    data object PurchasesUnavailable : PurchaseResult
}
