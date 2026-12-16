package com.dalmuina.fraseafrase.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

/**
 * Welcome state in the `settings` DataStore (key `welcome_completed`). Missing key or another type: not
 * completed. Unreadable store: completed, so the welcome is not repeated on every launch.
 */
class DataStoreWelcomeDataSource internal constructor(private val dataStore: DataStore<Preferences>) :
    WelcomeRepository {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context.settingsDataStore)

    // Read from the whole map: a typed key would throw ClassCastException if another type was stored.
    override val completed: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences.asMap().entries.firstOrNull { it.key.name == COMPLETED }?.value == true
        }
        .catch { error ->
            if (error is IOException) emit(true) else throw error
        }

    override suspend fun markCompleted() {
        dataStore.edit { it[booleanPreferencesKey(COMPLETED)] = true }
    }

    private companion object {
        const val COMPLETED = "welcome_completed"
    }
}
