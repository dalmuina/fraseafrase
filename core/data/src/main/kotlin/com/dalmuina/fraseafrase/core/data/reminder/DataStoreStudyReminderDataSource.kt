package com.dalmuina.fraseafrase.core.data.reminder

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import com.dalmuina.fraseafrase.core.data.settings.settingsDataStore
import com.dalmuina.fraseafrase.core.data.settings.valueOf
import com.dalmuina.fraseafrase.core.domain.reminder.PracticeDayRepository
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException
import javax.inject.Inject

/**
 * Study reminder setting and last practice day, both in the `settings` DataStore and common to every target
 * language (spec `study-reminder`). Reading never fails: a missing, mistyped, out of range or unreadable value
 * falls back to its default, independently of the others.
 */
class DataStoreStudyReminderDataSource internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val dispatcher: CoroutineDispatcher,
) : StudyReminderRepository,
    PracticeDayRepository {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ) : this(dataStore = context.settingsDataStore, dispatcher = dispatcher)

    override suspend fun reminder(): StudyReminder = withContext(dispatcher) {
        try {
            val preferences = dataStore.data.first()
            StudyReminder(
                enabled = valueOf(preferences, ENABLED.name) as? Boolean ?: StudyReminder.DEFAULT.enabled,
                time = timeOf(preferences) ?: StudyReminder.DEFAULT.time,
            )
        } catch (ignored: IOException) {
            StudyReminder.DEFAULT
        }
    }

    override suspend fun save(reminder: StudyReminder) = withContext(dispatcher) {
        dataStore.edit { preferences ->
            preferences[ENABLED] = reminder.enabled
            preferences[MINUTE_OF_DAY] = reminder.time.hour * MINUTES_PER_HOUR + reminder.time.minute
        }
        Unit
    }

    override suspend fun lastPracticeDay(): LocalDate? = withContext(dispatcher) {
        try {
            val stored = valueOf(dataStore.data.first(), LAST_PRACTICE_DAY.name) as? String
            stored?.let(LocalDate::parse)
        } catch (ignored: IOException) {
            null
        } catch (ignored: DateTimeParseException) {
            null
        }
    }

    override suspend fun record(day: LocalDate) = withContext(dispatcher) {
        try {
            dataStore.edit { preferences -> preferences[LAST_PRACTICE_DAY] = day.toString() }
        } catch (ignored: IOException) {
            // Best effort by contract: losing the date only causes one extra reminder.
        }
        Unit
    }

    private fun timeOf(preferences: Preferences): LocalTime? {
        val minuteOfDay = valueOf(preferences, MINUTE_OF_DAY.name) as? Int
        return minuteOfDay
            ?.takeIf { it in 0 until MINUTES_PER_DAY }
            ?.let { LocalTime.of(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) }
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("study_reminder_enabled")
        val MINUTE_OF_DAY = intPreferencesKey("study_reminder_minute_of_day")
        val LAST_PRACTICE_DAY = stringPreferencesKey("last_practice_day")
        const val MINUTES_PER_HOUR = 60
        const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
    }
}
