package com.dalmuina.fraseafrase.core.domain.purchases

import kotlinx.coroutines.flow.Flow

/**
 * Read port for the user's entitlements over phrase packs.
 *
 * Error contract: no operation throws on expected errors (unreadable storage, store down).
 * [refresh] absorbs the failure and leaves the cache untouched (ADR-0034).
 */
interface EntitlementRepository {
    /** Cached entitlements. Emits the initial state and every change. */
    val entitlements: Flow<Entitlements>

    /** Reconciles the cache with the store. Returns nothing: a failure neither throws nor changes the cache. */
    suspend fun refresh()
}
