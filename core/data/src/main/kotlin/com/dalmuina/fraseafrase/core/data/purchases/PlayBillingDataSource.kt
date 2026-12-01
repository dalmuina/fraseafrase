package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import com.dalmuina.fraseafrase.core.data.catalog.AssetPackDataSource
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackOffer
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import javax.inject.Inject

/** Outcome of asking Play for the products of a set of packs. */
sealed interface ProductsResult {
    data class Found(val products: List<PlayProduct>) : ProductsResult
    data object Unavailable : ProductsResult

    /** Play did not return the product of at least one requested pack. */
    data object Missing : ProductsResult
}

/** A Play purchase translated to packs; products outside the registry are dropped. */
data class PackPurchase(
    val packs: Set<PackId>,
    val state: PurchaseState,
    val isAcknowledged: Boolean,
    val token: String,
)

/** Play operations at pack level: maps packs to the product ids of the registry and back (ADR-0034). */
class PlayBillingDataSource @Inject constructor(
    private val gateway: BillingGateway,
    private val packs: AssetPackDataSource,
) {

    suspend fun offers(packIds: Set<PackId>): OffersResult {
        val productIds = packs.productIds()
        val packByProduct = packIds.mapNotNull { id -> productIds[id]?.let { it to id } }.toMap()
        if (packByProduct.isEmpty()) return OffersResult.Available(emptyList())
        return when (val result = fetch(packByProduct.keys.toList())) {
            is Fetched.Failure -> if (result.unavailable) OffersResult.PurchasesUnavailable else NO_OFFERS
            is Fetched.Success -> OffersResult.Available(
                result.products.mapNotNull { product ->
                    val price = Price(product.priceMicros, product.currencyCode)
                    packByProduct[product.productId]?.let { PackOffer(it, price) }
                },
            )
        }
    }

    suspend fun products(packIds: Set<PackId>): ProductsResult {
        val productIds = packs.productIds()
        val requested = packIds.map { productIds[it] }
        if (requested.any { it == null }) return ProductsResult.Missing
        val wanted = requested.filterNotNull()
        return when (val result = fetch(wanted)) {
            is Fetched.Failure -> if (result.unavailable) ProductsResult.Unavailable else ProductsResult.Missing
            is Fetched.Success ->
                if (result.products.map { it.productId }.toSet().containsAll(wanted)) {
                    ProductsResult.Found(result.products)
                } else {
                    ProductsResult.Missing
                }
        }
    }

    suspend fun launch(activity: Activity, products: List<PlayProduct>): BillingResponse =
        gateway.launchPurchaseFlow(activity, products)

    suspend fun queryPurchases(): Pair<BillingResponse, List<PackPurchase>> {
        val (response, purchases) = gateway.queryPurchases()
        return response to purchases.map { toPackPurchase(it) }
    }

    suspend fun toPackPurchase(purchase: PlayPurchase): PackPurchase {
        val packByProduct = packs.productIds().entries.associate { (pack, product) -> product to pack }
        return PackPurchase(
            packs = purchase.productIds.mapNotNull { packByProduct[it] }.toSet(),
            state = purchase.state,
            isAcknowledged = purchase.isAcknowledged,
            token = purchase.token,
        )
    }

    suspend fun acknowledge(token: String): BillingResponse = gateway.acknowledge(token)

    private suspend fun fetch(productIds: List<String>): Fetched {
        if (gateway.connect() != BillingResponse.Ok) return Fetched.Failure(unavailable = true)
        val (response, products) = gateway.productDetails(productIds)
        return when (response) {
            BillingResponse.Ok -> Fetched.Success(products)
            BillingResponse.Unavailable -> Fetched.Failure(unavailable = true)
            else -> Fetched.Failure(unavailable = false)
        }
    }

    private sealed interface Fetched {
        data class Success(val products: List<PlayProduct>) : Fetched
        data class Failure(val unavailable: Boolean) : Fetched
    }

    private companion object {
        val NO_OFFERS = OffersResult.Available(emptyList())
    }
}
