package com.dalmuina.fraseafrase.core.data.purchases

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackOffer
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

private val Context.simulatedPurchasesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "simulated_purchases",
)

/**
 * Simulated purchase system for the debug build. All its state lives in its own DataStore, so it holds nothing in
 * memory: the cached entitlements (what [entitlements] emits), what the simulated store recognizes and the controls.
 *
 * Reading never fails: an unreadable store, a value of another type, a blank id or a pack stored both as unlocked and
 * pending are all sanitized before building the domain types.
 */
class SimulatedPurchaseDataSource internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val dispatcher: CoroutineDispatcher,
) : EntitlementRepository,
    PurchaseRepository,
    SimulatedPurchaseControls {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ) : this(dataStore = context.simulatedPurchasesDataStore, dispatcher = dispatcher)

    override val entitlements: Flow<Entitlements> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::cachedEntitlements)
        .distinctUntilChanged()

    // An unreadable store leaves the cache as it was: reconciling never fails.
    override suspend fun refresh() = withContext(dispatcher) {
        try {
            dataStore.edit(::reconcile)
        } catch (ignored: IOException) {
            // Nothing to do: the cached entitlements stay.
        }
        Unit
    }

    override suspend fun offers(packIds: Set<PackId>): OffersResult = withContext(dispatcher) {
        try {
            if (isAvailable(dataStore.data.first())) {
                OffersResult.Available(packIds.map { PackOffer(it, PACK_PRICE) })
            } else {
                OffersResult.PurchasesUnavailable
            }
        } catch (ignored: IOException) {
            OffersResult.PurchasesUnavailable
        }
    }

    // Checks and writes share one `edit` transformation, so two consecutive purchases cannot both win.
    override suspend fun purchase(packIds: Set<PackId>): PurchaseResult = withContext(dispatcher) {
        try {
            var result: PurchaseResult = PurchaseResult.Error
            dataStore.edit { result = applyPurchase(it, packIds) }
            result
        } catch (ignored: IOException) {
            PurchaseResult.Error
        }
    }

    override suspend fun setNextOutcome(outcome: SimulatedOutcome) = withContext(dispatcher) {
        dataStore.edit { it[NEXT_OUTCOME] = outcome.name }
        Unit
    }

    override suspend fun setPurchasesAvailable(available: Boolean) = withContext(dispatcher) {
        dataStore.edit { it[PURCHASES_AVAILABLE] = available }
        Unit
    }

    override suspend fun completePendingPurchases() = withContext(dispatcher) {
        dataStore.edit(::unlockPending)
        Unit
    }

    override suspend fun refund(packId: PackId) = withContext(dispatcher) {
        dataStore.edit {
            remove(it, setOf(packId), STORE_UNLOCKED, STORE_PENDING)
        }
        Unit
    }

    override suspend fun clearCache() = withContext(dispatcher) {
        dataStore.edit {
            it.remove(CACHE_UNLOCKED)
            it.remove(CACHE_PENDING)
        }
        Unit
    }

    private fun reconcile(preferences: MutablePreferences) {
        if (!isAvailable(preferences)) return
        val unlocked = packIds(preferences, STORE_UNLOCKED)
        val pending = packIds(preferences, STORE_PENDING) - unlocked
        set(preferences, CACHE_UNLOCKED, unlocked)
        set(preferences, CACHE_PENDING, pending)
    }

    private fun unlockPending(preferences: MutablePreferences) {
        val pending = packIds(preferences, STORE_PENDING) + packIds(preferences, CACHE_PENDING)
        add(preferences, pending, CACHE_UNLOCKED, STORE_UNLOCKED)
        remove(preferences, pending, CACHE_PENDING, STORE_PENDING)
    }

    private fun applyPurchase(preferences: MutablePreferences, packIds: Set<PackId>): PurchaseResult = when {
        !isAvailable(preferences) -> PurchaseResult.PurchasesUnavailable
        packIds.isEmpty() -> PurchaseResult.Error
        packIds.any { it in knownPacks(preferences) } -> PurchaseResult.AlreadyOwned
        else -> applyOutcome(preferences, packIds)
    }

    private fun applyOutcome(preferences: MutablePreferences, packIds: Set<PackId>): PurchaseResult =
        when (nextOutcome(preferences)) {
            SimulatedOutcome.COMPLETE -> {
                add(preferences, packIds, CACHE_UNLOCKED, STORE_UNLOCKED)
                PurchaseResult.Completed(packIds)
            }

            SimulatedOutcome.PENDING -> {
                add(preferences, packIds, CACHE_PENDING, STORE_PENDING)
                PurchaseResult.Pending(packIds)
            }

            SimulatedOutcome.CANCEL -> PurchaseResult.Cancelled
            SimulatedOutcome.FAIL -> PurchaseResult.Error
        }

    private fun add(preferences: MutablePreferences, packIds: Set<PackId>, vararg keys: Preferences.Key<Set<String>>) {
        keys.forEach { set(preferences, it, packIds(preferences, it) + packIds) }
    }

    private fun remove(preferences: MutablePreferences, packIds: Set<PackId>, vararg keys: Preferences.Key<Set<String>>) {
        keys.forEach { set(preferences, it, packIds(preferences, it) - packIds) }
    }

    private fun set(preferences: MutablePreferences, key: Preferences.Key<Set<String>>, packIds: Set<PackId>) {
        preferences[key] = packIds.map { it.value }.toSet()
    }

    /** Every pack recognized by the cache or by the store, unlocked or pending. */
    private fun knownPacks(preferences: Preferences): Set<PackId> =
        listOf(CACHE_UNLOCKED, CACHE_PENDING, STORE_UNLOCKED, STORE_PENDING)
            .flatMap { packIds(preferences, it) }
            .toSet()

    private fun cachedEntitlements(preferences: Preferences): Entitlements {
        val unlocked = packIds(preferences, CACHE_UNLOCKED)
        return Entitlements(unlocked = unlocked, pending = packIds(preferences, CACHE_PENDING) - unlocked)
    }

    private fun isAvailable(preferences: Preferences): Boolean =
        valueOf(preferences, PURCHASES_AVAILABLE) as? Boolean ?: true

    private fun nextOutcome(preferences: Preferences): SimulatedOutcome {
        val stored = valueOf(preferences, NEXT_OUTCOME) as? String
        return SimulatedOutcome.entries.firstOrNull { it.name == stored } ?: SimulatedOutcome.COMPLETE
    }

    /** Pack ids stored under [key]; absent or of another type counts as empty, and blank ids are dropped. */
    private fun packIds(preferences: Preferences, key: Preferences.Key<Set<String>>): Set<PackId> =
        (valueOf(preferences, key) as? Set<*>).orEmpty()
            .filterIsInstance<String>()
            .filter { it.isNotBlank() }
            .map(::PackId)
            .toSet()

    // Read from the whole map: a typed read would throw ClassCastException on a value of another type.
    private fun valueOf(preferences: Preferences, key: Preferences.Key<*>): Any? =
        preferences.asMap().entries.firstOrNull { it.key.name == key.name }?.value

    private companion object {
        val CACHE_UNLOCKED = stringSetPreferencesKey("cache_unlocked")
        val CACHE_PENDING = stringSetPreferencesKey("cache_pending")
        val STORE_UNLOCKED = stringSetPreferencesKey("store_unlocked")
        val STORE_PENDING = stringSetPreferencesKey("store_pending")
        val NEXT_OUTCOME = stringPreferencesKey("next_outcome")
        val PURCHASES_AVAILABLE = booleanPreferencesKey("purchases_available")
        val PACK_PRICE = Price(amountMicros = 990_000, currencyCode = "EUR")
    }
}
