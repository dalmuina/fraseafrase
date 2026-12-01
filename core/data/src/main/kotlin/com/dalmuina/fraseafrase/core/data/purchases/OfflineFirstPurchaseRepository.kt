package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription
import javax.inject.Inject

/** Pack offers and purchases through Play (ADR-0034). */
class OfflineFirstPurchaseRepository @Inject constructor(
    private val billing: PlayBillingDataSource,
    private val cache: DataStoreEntitlementDataSource,
    private val delivery: PurchaseDelivery,
    private val activities: ForegroundActivityProvider,
) : PurchaseRepository {

    override suspend fun offers(packIds: Set<PackId>): OffersResult = billing.offers(packIds)

    override suspend fun purchase(packIds: Set<PackId>): PurchaseResult {
        if (packIds.isEmpty() || !delivery.tryStartFlow()) return PurchaseResult.Error
        var launched = false
        try {
            return when (val checked = check(packIds)) {
                is Checked.Rejected -> checked.result
                is Checked.Ready -> launchAndAwait(checked) { launched = true }
            }
        } finally {
            // After a successful launch the guard is released by the delivery (design D4, D6).
            if (!launched) delivery.releaseFlow()
        }
    }

    private suspend fun check(packIds: Set<PackId>): Checked {
        val found = billing.products(packIds)
        val owned = cache.entitlements.first()
        val activity = activities.current()
        return when {
            found == ProductsResult.Unavailable -> Checked.Rejected(PurchaseResult.PurchasesUnavailable)
            packIds.any { it in owned.unlocked || it in owned.pending } ->
                Checked.Rejected(PurchaseResult.AlreadyOwned)
            found !is ProductsResult.Found || activity == null -> Checked.Rejected(PurchaseResult.Error)
            else -> Checked.Ready(activity, found.products)
        }
    }

    private suspend fun launchAndAwait(ready: Checked.Ready, onLaunched: () -> Unit): PurchaseResult =
        coroutineScope {
            val subscribed = CompletableDeferred<Unit>()
            val awaiting = async(start = CoroutineStart.UNDISPATCHED) {
                delivery.delivered.onSubscription { subscribed.complete(Unit) }.first()
            }
            subscribed.await()
            val response = billing.launch(ready.activity, ready.products)
            if (response == BillingResponse.Ok) {
                onLaunched()
                resultOf(awaiting.await())
            } else {
                awaiting.cancel()
                resultOf(DeliveredUpdate(response, emptyList()))
            }
        }

    private fun resultOf(update: DeliveredUpdate): PurchaseResult = when (update.response) {
        BillingResponse.Ok -> okResultOf(update.purchases)
        BillingResponse.UserCanceled -> PurchaseResult.Cancelled
        BillingResponse.ItemAlreadyOwned -> PurchaseResult.AlreadyOwned
        BillingResponse.Unavailable -> PurchaseResult.PurchasesUnavailable
        BillingResponse.Error -> PurchaseResult.Error
    }

    private fun okResultOf(purchases: List<PackPurchase>): PurchaseResult {
        val purchased = purchases.filter { it.state == PurchaseState.PURCHASED }.flatMap { it.packs }.toSet()
        val pending = purchases.filter { it.state == PurchaseState.PENDING }.flatMap { it.packs }.toSet()
        return when {
            purchased.isNotEmpty() -> PurchaseResult.Completed(purchased)
            pending.isNotEmpty() -> PurchaseResult.Pending(pending)
            else -> PurchaseResult.Error
        }
    }

    private sealed interface Checked {
        data class Rejected(val result: PurchaseResult) : Checked
        data class Ready(val activity: Activity, val products: List<PlayProduct>) : Checked
    }
}
