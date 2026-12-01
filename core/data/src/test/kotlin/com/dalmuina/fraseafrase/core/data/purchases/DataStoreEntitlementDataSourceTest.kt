package com.dalmuina.fraseafrase.core.data.purchases

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreEntitlementDataSourceTest {

    @TempDir
    lateinit var tempDir: File

    private val p1 = PackId("p1")
    private val p2 = PackId("p2")

    private val unlockedKey = stringSetPreferencesKey("unlocked")
    private val pendingKey = stringSetPreferencesKey("pending")

    private fun TestScope.newStore(scope: CoroutineScope = backgroundScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
                File(tempDir, "entitlements.preferences_pb").toOkioPath()
            },
            scope = scope,
        )

    private fun TestScope.newSource(store: DataStore<Preferences> = newStore()) =
        DataStoreEntitlementDataSource(dataStore = store, dispatcher = UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `given no stored data when reading then there are no entitlements`() = runTest {
        // Given
        val source = newSource()

        // Then
        source.entitlements.first() shouldBe Entitlements.NONE
    }

    // Scenario: Reinicio sin Play
    @Test
    fun `given replaced entitlements when a new data source reads the same file then they are kept`() = runTest {
        // Given
        // Only one DataStore may be active per file, so the first one is closed before the restart.
        val firstProcess = Job()
        val firstScope = CoroutineScope(firstProcess + UnconfinedTestDispatcher(testScheduler))
        newSource(newStore(firstScope)).replace(Entitlements(unlocked = setOf(p1), pending = setOf(p2)))
        firstProcess.cancelAndJoin()

        // When
        val reread = newSource().entitlements.first()

        // Then
        reread shouldBe Entitlements(unlocked = setOf(p1), pending = setOf(p2))
    }

    @Test
    fun `given pending pack when unlocking it then it is unlocked and no longer pending`() = runTest {
        // Given
        val source = newSource()
        source.replace(Entitlements(unlocked = emptySet(), pending = setOf(p1, p2)))

        // When
        source.unlock(setOf(p1))

        // Then
        source.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = setOf(p2))
    }

    @Test
    fun `given unlocked pack when marking it pending then it stays unlocked`() = runTest {
        // Given
        val source = newSource()
        source.replace(Entitlements(unlocked = setOf(p1), pending = emptySet()))

        // When
        source.markPending(setOf(p1, p2))

        // Then
        source.entitlements.first() shouldBe Entitlements(unlocked = setOf(p1), pending = setOf(p2))
    }

    @Test
    fun `given blank ids and a pack in both sets when reading then they are sanitized`() = runTest {
        // Given
        val store = newStore()
        store.edit {
            it[unlockedKey] = setOf("p1", " ")
            it[pendingKey] = setOf("p1", "p2", "")
        }

        // When
        val entitlements = newSource(store).entitlements.first()

        // Then
        entitlements shouldBe Entitlements(unlocked = setOf(p1), pending = setOf(p2))
    }

    // Scenario: Caché ilegible
    @Test
    fun `given a store that fails when reading then there are no entitlements and no exception`() = runTest {
        // Given
        val failing = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("unreadable") }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                throw IOException("unwritable")
        }
        val source = newSource(failing)

        // When
        val entitlements = source.entitlements.first()
        source.unlock(setOf(p1))

        // Then
        entitlements shouldBe Entitlements.NONE
    }
}
