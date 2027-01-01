package com.dalmuina.fraseafrase.core.data.purchases

import com.dalmuina.fraseafrase.core.data.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/** A Play update already written to the entitlement cache: its response and its purchases at pack level. */
data class DeliveredUpdate(val response: BillingResponse, val purchases: List<PackPurchase>)

/**
 * Delivers Play purchase updates to the entitlement cache with app scope, so a purchase completes even if the
 * screen that started it is gone (ADR-0034).
 */
@Singleton
class PurchaseDelivery @Inject constructor(
    private val gateway: BillingGateway,
    private val billing: PlayBillingDataSource,
    private val cache: DataStoreEntitlementDataSource,
    @ApplicationScope private val scope: CoroutineScope,
) {

    private val cacheLock = Mutex()
    private val flowInProgress = AtomicBoolean(false)
    private val deliveredUpdates = MutableSharedFlow<DeliveredUpdate>(extraBufferCapacity = DELIVERED_BUFFER)
    private val ackLock = Mutex()
    private val ackInProgress = mutableSetOf<String>()

    /** Emitted after the cache is written and the guard released. */
    val delivered: SharedFlow<DeliveredUpdate> = deliveredUpdates.asSharedFlow()

    init {
        scope.launch { gateway.purchasesUpdates.collect { deliver(it) } }
    }

    /** Serializes every cache write of a delivery or a reconciliation. */
    suspend fun <T> withCacheLock(block: suspend () -> T): T = cacheLock.withLock { block() }

    /** Takes the guard of the purchase in progress; `false` if a flow is already running. */
    fun tryStartFlow(): Boolean = flowInProgress.compareAndSet(false, true)

    fun releaseFlow() {
        flowInProgress.set(false)
    }

    private suspend fun deliver(update: PurchasesUpdate) {
        val purchases = update.purchases.map { billing.toPackPurchase(it) }
        withCacheLock {
            purchases.forEach { purchase ->
                when (purchase.state) {
                    PurchaseState.PURCHASED -> cache.unlock(purchase.packs)
                    PurchaseState.PENDING -> cache.markPending(purchase.packs)
                    PurchaseState.OTHER -> Unit
                }
            }
        }
        releaseFlow()
        deliveredUpdates.emit(DeliveredUpdate(update.response, purchases))
        purchases
            .filter { it.state == PurchaseState.PURCHASED && !it.isAcknowledged }
            .forEach { scope.launch { acknowledgeWithRetry(it.token) } }
    }

    /**
     * Acknowledges [token] right away and, on failure, retries after 1, 2, 4, 8 and 16 s (6 attempts at most).
     * A token already being retried is skipped; whatever is left is picked up by the next reconciliation.
     */
    suspend fun acknowledgeWithRetry(token: String) {
        if (!ackLock.withLock { ackInProgress.add(token) }) return
        try {
            var wait = FIRST_RETRY_MS
            repeat(MAX_ATTEMPTS) { attempt ->
                if (billing.acknowledge(token) == BillingResponse.Ok) return
                if (attempt < MAX_ATTEMPTS - 1) {
                    delay(wait)
                    wait *= 2
                }
            }
        } finally {
            ackLock.withLock { ackInProgress.remove(token) }
        }
    }

    private companion object {
        const val DELIVERED_BUFFER = 16
        const val MAX_ATTEMPTS = 6
        const val FIRST_RETRY_MS = 1_000L
    }
}
