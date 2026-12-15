package com.dalmuina.fraseafrase.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreWelcomeDataSourceTest {

    private val ptPt = LanguageTag("pt-PT")

    private fun newStore(file: java.io.File, scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    // DataStore renombra un temporal sobre el fichero final; en Windows falla si el destino existe.
    private fun freshFile(): java.io.File =
        Files.createTempDirectory("welcome").resolve("settings.preferences_pb").toFile()

    // Scenario: Primer arranque (spec: welcome)
    @Test
    fun `given no stored value when observing then the welcome is not completed`() = runTest {
        // Given
        val source = DataStoreWelcomeDataSource(newStore(freshFile(), backgroundScope))

        // When / Then
        source.completed.first() shouldBe false
    }

    // Scenario: Arranque con la bienvenida completada (spec: welcome)
    @Test
    fun `given completed welcome when a new source reads the same file then it is completed`() = runTest {
        // Given
        val file = freshFile()
        val writerScope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        DataStoreWelcomeDataSource(newStore(file, writerScope)).markCompleted()
        writerScope.cancel()

        // When
        val source = DataStoreWelcomeDataSource(newStore(file, backgroundScope))

        // Then
        source.completed.first() shouldBe true
    }

    // Scenario: Primer arranque, clave de otro tipo (spec: welcome)
    @Test
    fun `given a key of another type when observing then the welcome is not completed`() = runTest {
        // Given
        val store = newStore(freshFile(), backgroundScope)
        store.edit { it[stringPreferencesKey("welcome_completed")] = "true" }

        // When / Then
        DataStoreWelcomeDataSource(store).completed.first() shouldBe false
    }

    // Scenario: Almacén ilegible (spec: welcome)
    @Test
    fun `given an unreadable store when observing then the welcome counts as completed`() = runTest {
        // Given
        val unreadable = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("unreadable") }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                error("not used in this test")
        }

        // When / Then
        DataStoreWelcomeDataSource(unreadable).completed.first() shouldBe true
    }

    // Scenario: Usuario que ya practicaba antes de existir la bienvenida (spec: welcome)
    @Test
    fun `given saved settings when marking completed then the settings are unchanged`() = runTest {
        // Given
        val store = InMemoryPreferencesStore()
        val settings = DataStoreSettingsDataSource(
            dataStore = store,
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            catalogRepository = FakeCatalogRepository.withCatalogs(emptyMap()),
        )
        val saved = UserSettings(cefrLevel = CefrLevel.B1, batchSize = BatchSize(25))
        settings.save(ptPt, saved)

        // When
        DataStoreWelcomeDataSource(store).markCompleted()

        // Then
        settings.settings(ptPt) shouldBe saved
    }

    // En Windows la segunda escritura sobre un mismo fichero falla, así que este test usa un almacén en memoria.
    private class InMemoryPreferencesStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }
}
