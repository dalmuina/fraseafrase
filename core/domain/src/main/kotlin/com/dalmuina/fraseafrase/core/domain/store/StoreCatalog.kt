package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.Price

/** Content of the pack store: every registered pack, in registry order. */
data class StoreCatalog(val packs: List<StorePack>, val purchasesAvailable: Boolean) {

    /**
     * Sum of the prices of the selected packs that are for sale, in the currency of the first pack for sale.
     * Returns null when no pack is for sale.
     */
    fun totalOf(selection: Set<PackId>): Price? {
        val forSale = packs.mapNotNull { pack ->
            (pack.status as? StorePackStatus.ForSale)?.let { pack.id to it.price }
        }
        val currencyCode = forSale.firstOrNull()?.second?.currencyCode ?: return null
        val amountMicros = forSale.filter { (id, _) -> id in selection }.sumOf { (_, price) -> price.amountMicros }
        return Price(amountMicros, currencyCode)
    }
}
