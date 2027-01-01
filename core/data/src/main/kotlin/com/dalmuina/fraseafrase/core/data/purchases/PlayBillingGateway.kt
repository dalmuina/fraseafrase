package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Play Billing adapter of [BillingGateway]: only translates types, no business logic (ADR-0034). */
@Singleton
class PlayBillingGateway @Inject constructor(
    @ApplicationContext context: Context,
) : BillingGateway {

    private val updates = MutableSharedFlow<PurchasesUpdate>(extraBufferCapacity = UPDATES_BUFFER)

    override val purchasesUpdates: Flow<PurchasesUpdate> = updates.asSharedFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(
            PurchasesUpdatedListener { result, purchases ->
                updates.tryEmit(
                    PurchasesUpdate(billingResponseOf(result.responseCode), purchases.orEmpty().map { it.toPlay() }),
                )
            },
        )
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override suspend fun connect(): BillingResponse {
        if (client.isReady) return BillingResponse.Ok
        val result = CompletableDeferred<BillingResponse>()
        client.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    result.complete(billingResponseOf(billingResult.responseCode))
                }

                override fun onBillingServiceDisconnected() {
                    result.complete(BillingResponse.Unavailable)
                }
            },
        )
        return result.await()
    }

    override suspend fun productDetails(productIds: List<String>): Pair<BillingResponse, List<PlayProduct>> {
        val products = productIds.map {
            QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(ProductType.INAPP).build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        val result = client.queryProductDetails(params)
        return billingResponseOf(result.billingResult.responseCode) to
            result.productDetailsList.orEmpty().mapNotNull { it.toPlay() }
    }

    override suspend fun launchPurchaseFlow(activity: Activity, products: List<PlayProduct>): BillingResponse {
        val productParams = products.mapNotNull { product ->
            (product.details as? ProductDetails)?.let {
                BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(it).build()
            }
        }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(productParams).build()
        return billingResponseOf(client.launchBillingFlow(activity, params).responseCode)
    }

    override suspend fun queryPurchases(): Pair<BillingResponse, List<PlayPurchase>> {
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        val result = client.queryPurchasesAsync(params)
        return billingResponseOf(result.billingResult.responseCode) to result.purchasesList.map { it.toPlay() }
    }

    override suspend fun acknowledge(purchaseToken: String): BillingResponse {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchaseToken).build()
        return billingResponseOf(client.acknowledgePurchase(params).responseCode)
    }

    private fun Purchase.toPlay() = PlayPurchase(
        productIds = productsList.map { it.productId },
        state = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> PurchaseState.PURCHASED
            Purchase.PurchaseState.PENDING -> PurchaseState.PENDING
            else -> PurchaseState.OTHER
        },
        isAcknowledged = isAcknowledged,
        token = purchaseToken,
    )

    private fun ProductDetails.toPlay(): PlayProduct? = oneTimePurchaseOfferDetails?.let {
        PlayProduct(
            productId = productId,
            priceMicros = it.priceAmountMicros,
            currencyCode = it.priceCurrencyCode,
            details = this,
        )
    }

    private companion object {
        const val UPDATES_BUFFER = 16
    }
}
