package com.dalmuina.fraseafrase.core.data.purchases

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

private val Context.entitlementsDataStore: DataStore<Preferences> by preferencesDataStore(name = "entitlements")

/**
 * Local cache of the user's entitlements, kept so they survive restarts without Play (ADR-0034).
 *
 * Reading never fails: an unreadable store, a blank id or a pack stored both as unlocked and pending are sanitized.
 * Writes are atomic and absorb [IOException].
 */
class DataStoreEntitlementDataSource internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val dispatcher: CoroutineDispatcher,
) {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ) : this(dataStore = context.entitlementsDataStore, dispatcher = dispatcher)

    val entitlements: Flow<Entitlements> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::toEntitlements)
        .distinctUntilChanged()

    suspend fun replace(entitlements: Entitlements) = write {
        set(it, UNLOCKED, entitlements.unlocked)
        set(it, PENDING, entitlements.pending)
    }

    /** Unlocks [packs] and removes them from the pending ones. */
    suspend fun unlock(packs: Set<PackId>) = write {
        set(it, UNLOCKED, packIds(it, UNLOCKED) + packs)
        set(it, PENDING, packIds(it, PENDING) - packs)
    }

    /** Marks [packs] as pending, except those already unlocked. */
    suspend fun markPending(packs: Set<PackId>) = write {
        set(it, PENDING, packIds(it, PENDING) + (packs - packIds(it, UNLOCKED)))
    }

    private suspend fun write(transform: (MutablePreferences) -> Unit) = withContext(dispatcher) {
        try {
            dataStore.edit(transform)
        } catch (ignored: IOException) {
            // Nothing to do: the cache stays as it was.
        }
        Unit
    }

    private fun toEntitlements(preferences: Preferences): Entitlements {
        val unlocked = packIds(preferences, UNLOCKED)
        return Entitlements(unlocked = unlocked, pending = packIds(preferences, PENDING) - unlocked)
    }

    private fun set(preferences: MutablePreferences, key: Preferences.Key<Set<String>>, packs: Set<PackId>) {
        preferences[key] = packs.map { it.value }.toSet()
    }

    // Read from the whole map: a typed read would throw ClassCastException on a value of another type.
    private fun packIds(preferences: Preferences, key: Preferences.Key<Set<String>>): Set<PackId> =
        (preferences.asMap().entries.firstOrNull { it.key.name == key.name }?.value as? Set<*>).orEmpty()
            .filterIsInstance<String>()
            .filter { it.isNotBlank() }
            .map(::PackId)
            .toSet()

    private companion object {
        val UNLOCKED = stringSetPreferencesKey("unlocked")
        val PENDING = stringSetPreferencesKey("pending")
    }
}
