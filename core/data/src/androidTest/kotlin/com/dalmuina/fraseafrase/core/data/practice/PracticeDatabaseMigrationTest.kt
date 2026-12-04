package com.dalmuina.fraseafrase.core.data.practice

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Requisito "Migración del estado de práctica a la versión 2" de practice-persistence (ADR-0030, design D7).
@RunWith(AndroidJUnit4::class)
class PracticeDatabaseMigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val databaseFile = instrumentation.targetContext.getDatabasePath(DATABASE_NAME).apply {
        parentFile?.mkdirs()
        delete()
    }

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = databaseFile,
        driver = BundledSQLiteDriver(),
        databaseClass = PracticeDatabase::class,
        databaseFactory = { PracticeDatabase_Impl() },
    )

    // Scenario: El progreso de la versión 1 se conserva con revisión 1 (spec: practice-persistence)
    @Test
    fun givenVersion1Progress_whenMigrating_thenItIsKeptWithRevision1() = runTest {
        // Given
        helper.createDatabase(1).use { connection ->
            connection.execSQL(
                "INSERT INTO phrase_progress (phrase_id, target_locale, level, streak, answered_in_batch, " +
                    "due_at_session, batch_position, last_answered_session, consecutive_sessions, " +
                    "last_miss_session) VALUES ('A', 'pt-PT', 3, 2, 1, 20, 4, 18, 1, NULL)",
            )
        }

        // When
        helper.runMigrationsAndValidate(2).use { connection ->
            // Then
            val row = connection.singleRow(
                "SELECT level, streak, due_at_session, batch_position, last_answered_session, revision " +
                    "FROM phrase_progress WHERE phrase_id = 'A' AND target_locale = 'pt-PT'",
            )
            assertEquals(listOf(3L, 2L, 20L, 4L, 18L, 1L), row)
        }
    }

    // Scenario: La tanda activa y el contador se conservan tras migrar (spec: practice-persistence)
    @Test
    fun givenVersion1ActiveBatchAndCounter_whenMigrating_thenTheyAreKept() = runTest {
        // Given
        helper.createDatabase(1).use { connection ->
            connection.execSQL(
                "INSERT INTO active_batch (target_locale, capacity, hits, misses, levelUps) " +
                    "VALUES ('pt-PT', 10, 3, 1, 0)",
            )
            connection.execSQL("INSERT INTO session_counter (target_locale, session_count) VALUES ('pt-PT', 7)")
        }

        // When
        helper.runMigrationsAndValidate(2).use { connection ->
            // Then
            assertEquals(
                listOf(10L, 3L, 1L),
                connection.singleRow("SELECT capacity, hits, misses FROM active_batch WHERE target_locale = 'pt-PT'"),
            )
            assertEquals(
                listOf(7L),
                connection.singleRow("SELECT session_count FROM session_counter WHERE target_locale = 'pt-PT'"),
            )
        }
    }

    private fun SQLiteConnection.singleRow(sql: String): List<Long> = prepare(sql).use { statement ->
        check(statement.step()) { "No row returned by: $sql" }
        List(statement.getColumnCount()) { statement.getLong(it) }
    }

    private companion object {
        const val DATABASE_NAME = "practice-migration-test.db"
    }
}
