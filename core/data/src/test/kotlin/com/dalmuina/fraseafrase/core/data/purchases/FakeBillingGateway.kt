package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** Test double of [BillingGateway]: configurable responses per operation, counters and emitted updates. */
class FakeBillingGateway : BillingGateway {

    private val updates = MutableSharedFlow<PurchasesUpdate>(extraBufferCapacity = UPDATES_BUFFER)

    override val purchasesUpdates: Flow<PurchasesUpdate> = updates

    var connectResponse: BillingResponse = BillingResponse.Ok
    var productDetailsResponse: BillingResponse = BillingResponse.Ok
    var products: List<PlayProduct> = emptyList()
    var launchResponse: BillingResponse = BillingResponse.Ok
    var queryResponse: BillingResponse = BillingResponse.Ok
    var purchases: List<PlayPurchase> = emptyList()
    var acknowledgeResponse: BillingResponse = BillingResponse.Ok

    /** The first [failingAcknowledgements] confirmations answer [BillingResponse.Error]. */
    var failingAcknowledgements: Int = 0

    var connectCount: Int = 0
        private set
    val launchedProducts: MutableList<List<PlayProduct>> = mutableListOf()
    val acknowledgedTokens: MutableList<String> = mutableListOf()

    val launchCount: Int get() = launchedProducts.size
    val acknowledgeCount: Int get() = acknowledgedTokens.size

    fun emit(update: PurchasesUpdate) {
        updates.tryEmit(update)
    }

    override suspend fun connect(): BillingResponse {
        connectCount++
        return connectResponse
    }

    /** When set, [productDetails] suspends until it completes. */
    var productDetailsGate: CompletableDeferred<Unit>? = null

    override suspend fun productDetails(productIds: List<String>): Pair<BillingResponse, List<PlayProduct>> {
        productDetailsGate?.await()
        return productDetailsResponse to products.filter { it.productId in productIds }
    }

    override suspend fun launchPurchaseFlow(activity: Activity, products: List<PlayProduct>): BillingResponse {
        launchedProducts += products
        return launchResponse
    }

    /** When set, [queryPurchases] suspends until it completes. */
    var queryGate: CompletableDeferred<Unit>? = null

    override suspend fun queryPurchases(): Pair<BillingResponse, List<PlayPurchase>> {
        queryGate?.await()
        return queryResponse to purchases
    }

    override suspend fun acknowledge(purchaseToken: String): BillingResponse {
        acknowledgedTokens += purchaseToken
        if (failingAcknowledgements > 0) {
            failingAcknowledgements--
            return BillingResponse.Error
        }
        return acknowledgeResponse
    }

    private companion object {
        const val UPDATES_BUFFER = 16
    }
}
