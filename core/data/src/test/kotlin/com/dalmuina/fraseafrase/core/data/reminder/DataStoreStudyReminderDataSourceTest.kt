package com.dalmuina.fraseafrase.core.data.reminder

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import java.nio.file.Files
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreStudyReminderDataSourceTest {

    private val enabledKey = booleanPreferencesKey("study_reminder_enabled")
    private val minuteKey = intPreferencesKey("study_reminder_minute_of_day")
    private val lastPracticeDayKey = stringPreferencesKey("last_practice_day")

    private val halfPastSeven = LocalTime.of(7, 30)
    private val minuteOfHalfPastSeven = 450

    private fun newSource(store: DataStore<Preferences>) =
        DataStoreStudyReminderDataSource(dataStore = store, dispatcher = UnconfinedTestDispatcher())

    private fun inMemoryStore(initial: Preferences = emptyPreferences()): DataStore<Preferences> =
        object : DataStore<Preferences> {
            private var current = initial

            override val data: Flow<Preferences> = flow { emit(current) }

            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                current = transform(current)
                return current
            }
        }

    private val unreadableStore = object : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("unreadable") }

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            error("not used in this test")
    }

    private val unwritableStore = object : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { emit(emptyPreferences()) }

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            throw IOException("write failed")
    }

    // Scenario: Valores por defecto (spec: study-reminder)
    @Test
    fun `given no saved reminder when reading it then it is disabled at 20`() = runTest {
        // Given
        val source = newSource(inMemoryStore())

        // When
        val reminder = source.reminder()

        // Then
        reminder shouldBe StudyReminder(enabled = false, time = LocalTime.of(20, 0))
    }

    // Scenario: Se conserva lo guardado (spec: study-reminder)
    @Test
    fun `given a saved reminder when a new store reads the same file then returns it`() = runTest {
        // Given
        val file = Files.createTempDirectory("reminder").resolve("settings.preferences_pb").toFile()
        val writerScope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        val writer = PreferenceDataStoreFactory.create(scope = writerScope, produceFile = { file })
        newSource(writer).save(StudyReminder(enabled = true, time = halfPastSeven))
        writerScope.cancel()

        // When
        val reader = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        val reminder = newSource(reader).reminder()

        // Then
        reminder shouldBe StudyReminder(enabled = true, time = halfPastSeven)
    }

    // Scenario: Hora no válida (spec: study-reminder)
    @Test
    fun `given an enabled reminder with an out of range minute when reading it then the time is 20`() = runTest {
        listOf(-1, 1440).forEach { minute ->
            // Given
            val source = newSource(inMemoryStore(mutablePreferencesOf(enabledKey to true, minuteKey to minute)))

            // When
            val reminder = source.reminder()

            // Then
            reminder shouldBe StudyReminder(enabled = true, time = LocalTime.of(20, 0))
        }
    }

    // Scenario: Hora no válida (spec: study-reminder)
    @Test
    fun `given an enabled reminder with a text as minute when reading it then the time is 20`() = runTest {
        // Given
        val textMinuteKey = stringPreferencesKey(minuteKey.name)
        val source = newSource(inMemoryStore(mutablePreferencesOf(enabledKey to true, textMinuteKey to "450")))

        // When
        val reminder = source.reminder()

        // Then
        reminder shouldBe StudyReminder(enabled = true, time = LocalTime.of(20, 0))
    }

    // Scenario: Activación de otro tipo (spec: study-reminder)
    @Test
    fun `given a text as enabled flag when reading the reminder then it is disabled and keeps the time`() = runTest {
        // Given
        val textEnabledKey = stringPreferencesKey(enabledKey.name)
        val stored = mutablePreferencesOf(textEnabledKey to "true", minuteKey to minuteOfHalfPastSeven)
        val source = newSource(inMemoryStore(stored))

        // When
        val reminder = source.reminder()

        // Then
        reminder shouldBe StudyReminder(enabled = false, time = halfPastSeven)
    }

    // Scenario: Almacén ilegible (spec: study-reminder)
    @Test
    fun `given an unreadable store when reading the reminder then returns the default without error`() = runTest {
        // Given
        val source = newSource(unreadableStore)

        // When
        val reminder = source.reminder()

        // Then
        reminder shouldBe StudyReminder.DEFAULT
    }

    // design D4: saving the reminder propagates the write failure, like the rest of the settings
    @Test
    fun `given an unwritable store when saving the reminder then the failure is propagated`() = runTest {
        // Given
        val source = newSource(unwritableStore)

        // When / Then
        shouldThrow<IOException> { source.save(StudyReminder(enabled = true, time = halfPastSeven)) }
    }

    // Requirement: Fecha de la última práctica (spec: study-reminder)
    @Test
    fun `given a recorded practice day when reading it then returns the same date`() = runTest {
        // Given
        val source = newSource(inMemoryStore())
        source.record(LocalDate.of(2027, 1, 10))

        // When
        val day = source.lastPracticeDay()

        // Then
        day shouldBe LocalDate.of(2027, 1, 10)
    }

    // Requirement: Fecha de la última práctica (spec: study-reminder)
    @Test
    fun `given no recorded practice day when reading it then returns null`() = runTest {
        // Given
        val source = newSource(inMemoryStore())

        // When
        val day = source.lastPracticeDay()

        // Then
        day.shouldBeNull()
    }

    // design D4: an unreadable date is no date
    @Test
    fun `given an unparseable practice day when reading it then returns null`() = runTest {
        // Given
        val source = newSource(inMemoryStore(mutablePreferencesOf(lastPracticeDayKey to "10/01/2027")))

        // When
        val day = source.lastPracticeDay()

        // Then
        day.shouldBeNull()
    }

    // design D4: a value of another type is no date
    @Test
    fun `given a practice day stored with another type when reading it then returns null`() = runTest {
        // Given
        val intDayKey = intPreferencesKey(lastPracticeDayKey.name)
        val source = newSource(inMemoryStore(mutablePreferencesOf(intDayKey to 20270110)))

        // When
        val day = source.lastPracticeDay()

        // Then
        day.shouldBeNull()
    }

    // design D4: an unreadable store is no date
    @Test
    fun `given an unreadable store when reading the practice day then returns null without error`() = runTest {
        // Given
        val source = newSource(unreadableStore)

        // When
        val day = source.lastPracticeDay()

        // Then
        day.shouldBeNull()
    }

    // Scenario: No se puede guardar la fecha (spec: study-reminder)
    @Test
    fun `given an unwritable store when recording a practice day then no error is thrown`() = runTest {
        // Given
        val source = newSource(unwritableStore)

        // When / Then
        source.record(LocalDate.of(2027, 1, 10))
    }
}
