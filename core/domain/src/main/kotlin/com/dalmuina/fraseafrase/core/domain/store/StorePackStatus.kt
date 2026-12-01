package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.Price

/** How a pack is offered in the store. */
sealed interface StorePackStatus {

    /** Locked and for sale at [price]. */
    data class ForSale(val price: Price) : StorePackStatus

    /** Locked without an offer, or with purchases unavailable. */
    data object NotForSale : StorePackStatus

    data object Pending : StorePackStatus

    data object Owned : StorePackStatus
}
