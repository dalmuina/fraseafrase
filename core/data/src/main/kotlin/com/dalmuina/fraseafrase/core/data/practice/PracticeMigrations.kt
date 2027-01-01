package com.dalmuina.fraseafrase.core.data.practice

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * El nivel máximo baja de 5 a 4 (ADR-0037, design D2 de `remove-platinum-level`). El esquema no cambia, así que Room no
 * puede deducirla: convierte los niveles 5 en 4 y borra los triggers de nivel, que `onOpen` recrea después con el
 * límite nuevo.
 */
internal val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("UPDATE phrase_progress SET level = 4 WHERE level > 4")
        connection.execSQL("DROP TRIGGER IF EXISTS phrase_progress_level_range_insert")
        connection.execSQL("DROP TRIGGER IF EXISTS phrase_progress_level_range_update")
    }
}
