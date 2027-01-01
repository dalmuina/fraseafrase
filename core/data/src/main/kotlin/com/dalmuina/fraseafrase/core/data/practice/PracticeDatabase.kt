package com.dalmuina.fraseafrase.core.data.practice

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * Base de datos del estado del usuario (ADR-0019, ADR-0030). La versión 1 es la de 1.0.0: ADR-0030 retoma la versión
 * inicial 1 que fijó el ADR-0013, ya sustituido, y los cambios de esquema de la fase pre-1.0.0 se fusionaron en ella
 * (design D1 de `reset-database-v1`). La versión 2 añade `phrase_progress.revision` (design D6 de `replace-phrases`).
 * La versión 3 tiene las mismas tablas y baja el nivel máximo a 4 ([MIGRATION_2_3], design D2 de
 * `remove-platinum-level`). El esquema se exporta a `core/data/schemas`. Cualquier subida de versión necesita su
 * migración y sus tests (ADR-0030).
 */
@Database(
    entities = [PhraseProgressEntity::class, ActiveBatchEntity::class, SessionCounterEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class PracticeDatabase : RoomDatabase() {

    abstract fun phraseProgressDao(): PhraseProgressDao

    abstract fun activeBatchDao(): ActiveBatchDao

    abstract fun sessionCounterDao(): SessionCounterDao
}
