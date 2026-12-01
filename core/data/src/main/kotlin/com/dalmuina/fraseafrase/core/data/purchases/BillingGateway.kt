package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import com.android.billingclient.api.BillingClient.BillingResponseCode
import kotlinx.coroutines.flow.Flow

/** Thin seam over the Play `BillingClient`, without logic of its own (ADR-0034). */
interface BillingGateway {

    /** Results delivered by the single purchase listener of the client. */
    val purchasesUpdates: Flow<PurchasesUpdate>

    /** Connects to Play; [BillingResponse.Ok] if the client is already ready. */
    suspend fun connect(): BillingResponse

    suspend fun productDetails(productIds: List<String>): Pair<BillingResponse, List<PlayProduct>>

    suspend fun launchPurchaseFlow(activity: Activity, products: List<PlayProduct>): BillingResponse

    /** In-app (one-time) purchases the user owns. */
    suspend fun queryPurchases(): Pair<BillingResponse, List<PlayPurchase>>

    suspend fun acknowledge(purchaseToken: String): BillingResponse
}

/** [details] carries the Play object needed to launch the purchase flow; fakes leave it `null`. */
data class PlayProduct(
    val productId: String,
    val priceMicros: Long,
    val currencyCode: String,
    val details: Any? = null,
)

data class PlayPurchase(
    val productIds: List<String>,
    val state: PurchaseState,
    val isAcknowledged: Boolean,
    val token: String,
)

enum class PurchaseState { PURCHASED, PENDING, OTHER }

sealed interface BillingResponse {
    data object Ok : BillingResponse
    data object UserCanceled : BillingResponse
    data object ItemAlreadyOwned : BillingResponse
    data object Unavailable : BillingResponse
    data object Error : BillingResponse
}

data class PurchasesUpdate(val response: BillingResponse, val purchases: List<PlayPurchase>)

/** Translates a Play `BillingResponseCode`. */
fun billingResponseOf(code: Int): BillingResponse = when (code) {
    BillingResponseCode.OK -> BillingResponse.Ok
    BillingResponseCode.USER_CANCELED -> BillingResponse.UserCanceled
    BillingResponseCode.ITEM_ALREADY_OWNED -> BillingResponse.ItemAlreadyOwned
    BillingResponseCode.BILLING_UNAVAILABLE,
    BillingResponseCode.SERVICE_UNAVAILABLE,
    BillingResponseCode.SERVICE_DISCONNECTED,
    BillingResponseCode.FEATURE_NOT_SUPPORTED,
    BillingResponseCode.NETWORK_ERROR,
    -> BillingResponse.Unavailable
    else -> BillingResponse.Error
}
