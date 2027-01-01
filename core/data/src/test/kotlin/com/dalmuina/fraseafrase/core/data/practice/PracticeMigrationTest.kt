package com.dalmuina.fraseafrase.core.data.practice

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

// Requisito "Migración del estado de práctica a la versión 3" de practice-persistence (ADR-0030, ADR-0037, design D2).
// La base de la versión 2 tiene el mismo esquema que la 3 y solo se distingue por los triggers de nivel, que Room no
// conoce: se crea con Room y se convierte en una de la versión 2 con una conexión directa.
class PracticeMigrationTest {

    @TempDir
    lateinit var directory: Path

    // Scenario: Una frase en Diamante sigue en Diamante (spec: practice-persistence)
    @Test
    fun `given a version 2 phrase at level 5 when opening the database then it is at level 4`() = runTest {
        // Given
        createVersion2Database(insertOf(phrase("A", level = 5).copy(streak = 1, dueAtSession = 30, revision = 2)))

        // When
        val database = openDatabase()
        val phrase = database.phraseProgressDao().all(targetLocale = PT_PT).single()
        database.close()

        // Then
        phrase.level shouldBe 4
        phrase.streak shouldBe 1
        phrase.dueAtSession shouldBe 30
        phrase.revision shouldBe 2
    }

    // Scenario: Una frase en Platino pasa a Diamante (spec: practice-persistence)
    @Test
    fun `given a version 2 phrase at level 4 when opening the database then it stays at level 4`() = runTest {
        // Given
        createVersion2Database(insertOf(phrase("A", level = 4).copy(streak = 2, dueAtSession = 20)))

        // When
        val database = openDatabase()
        val phrase = database.phraseProgressDao().all(targetLocale = PT_PT).single()
        database.close()

        // Then
        phrase.level shouldBe 4
        phrase.streak shouldBe 2
        phrase.dueAtSession shouldBe 20
    }

    // Scenario: Los niveles de 0 a 3 no cambian al migrar (spec: practice-persistence)
    @Test
    fun `given version 2 phrases at levels 0 to 3 when opening the database then they keep their levels`() = runTest {
        // Given
        createVersion2Database(*(0..3).map { insertOf(phrase("L$it", level = it)) }.toTypedArray())

        // When
        val database = openDatabase()
        val levels = database.phraseProgressDao().all(targetLocale = PT_PT).associate { it.phraseId to it.level }
        database.close()

        // Then
        levels shouldBe mapOf("L0" to 0, "L1" to 1, "L2" to 2, "L3" to 3)
    }

    // Scenario: La tanda activa y el contador se conservan al migrar a la versión 3 (spec: practice-persistence)
    @Test
    fun `given a version 2 active batch and counter when opening the database then they are kept`() = runTest {
        // Given
        createVersion2Database(
            "INSERT INTO active_batch (target_locale, capacity, hits, misses, levelUps) VALUES ('$PT_PT', 10, 3, 1, 0)",
            insertOf(phrase("A", level = 5).copy(batchPosition = 0)),
            "INSERT INTO session_counter (target_locale, session_count) VALUES ('$PT_PT', 7)",
        )

        // When
        val database = openDatabase()
        val batch = database.activeBatchDao().byLocale(PT_PT).shouldNotBeNull()
        val phrase = database.phraseProgressDao().all(targetLocale = PT_PT).single()
        val counter = database.sessionCounterDao().byLocale(PT_PT).shouldNotBeNull()
        database.close()

        // Then
        batch.capacity shouldBe 10
        batch.hits shouldBe 3
        batch.misses shouldBe 1
        phrase.batchPosition shouldBe 0
        counter.sessionCount shouldBe 7
    }

    // Scenario: Una base migrada rechaza un nivel 5 (spec: practice-persistence)
    @Test
    fun `given a migrated version 2 database when saving a level 5 phrase then it is rejected`() = runTest {
        // Given: una base de la versión 2, cuyos triggers admiten hasta el nivel 5, ya migrada
        createVersion2Database()
        val database = openDatabase()
        val dao = database.phraseProgressDao()

        // When / Then
        shouldThrow<SQLiteException> {
            dao.insert(phrase("A", level = 5))
        }
        dao.all(targetLocale = PT_PT).map { it.level } shouldNotContain 5
        database.close()
    }

    /** Crea en disco una base de la versión 2, con sus triggers de nivel hasta 5, y ejecuta [inserts]. */
    private suspend fun createVersion2Database(vararg inserts: String) {
        val database = openDatabase()
        database.phraseProgressDao().all(targetLocale = PT_PT)
        database.close()

        val connection = BundledSQLiteDriver().open(databasePath())
        try {
            listOf("INSERT", "UPDATE").forEach { event ->
                val name = "phrase_progress_level_range_${event.lowercase()}"
                connection.execSQL("DROP TRIGGER IF EXISTS $name")
                connection.execSQL(
                    "CREATE TRIGGER $name BEFORE $event ON phrase_progress " +
                        "WHEN NEW.level < 0 OR NEW.level > 5 BEGIN SELECT RAISE(ABORT, 'level must be 0..5'); END",
                )
            }
            inserts.forEach { connection.execSQL(it) }
            connection.execSQL("PRAGMA user_version = 2")
        } finally {
            connection.close()
        }
    }

    private fun phrase(id: String, level: Int) = PhraseProgressEntity(
        phraseId = id,
        targetLocale = PT_PT,
        level = level,
        streak = 0,
        answeredInBatch = false,
        dueAtSession = 0,
        batchPosition = null,
    )

    /** SQL directo para [phrase], que Room no puede insertar en la base de la versión 2 sin abrirla y migrarla. */
    private fun insertOf(phrase: PhraseProgressEntity): String = with(phrase) {
        "INSERT INTO phrase_progress (phrase_id, target_locale, level, streak, answered_in_batch, due_at_session, " +
            "batch_position, consecutive_sessions, revision) VALUES ('$phraseId', '$targetLocale', $level, " +
            "$streak, 0, $dueAtSession, ${batchPosition ?: "NULL"}, 0, $revision)"
    }

    private fun databasePath(): String = directory.resolve("practice.db").toString()

    private fun openDatabase(): PracticeDatabase =
        Room.databaseBuilder<PracticeDatabase>(databasePath()) { PracticeDatabase_Impl() }
            .withPracticeSetup()
            .build()

    private companion object {
        const val PT_PT = "pt-PT"
    }
}
