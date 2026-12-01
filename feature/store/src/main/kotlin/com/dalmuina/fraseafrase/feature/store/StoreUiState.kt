package com.dalmuina.fraseafrase.feature.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.store.StorePack
import com.dalmuina.fraseafrase.core.domain.store.StorePackStatus

sealed interface StoreUiState {

    data object Loading : StoreUiState

    /** [total] is null when no pack is for sale. */
    data class Loaded(
        val packs: List<StorePack>,
        val purchasesAvailable: Boolean,
        val selection: Set<PackId> = emptySet(),
        val expanded: Set<PackId> = emptySet(),
        val total: Price? = null,
        val isPurchasing: Boolean = false,
        val message: StoreMessage? = null,
    ) : StoreUiState {

        val canSelectAll: Boolean
            get() = purchasesAvailable && packs.any { it.status is StorePackStatus.ForSale }

        val canPurchase: Boolean
            get() = selection.isNotEmpty() && !isPurchasing
    }
}
