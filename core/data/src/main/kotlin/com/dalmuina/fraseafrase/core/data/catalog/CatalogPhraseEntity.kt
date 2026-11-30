package com.dalmuina.fraseafrase.core.data.catalog

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index

/** [CatalogPhraseEntity.catalogSource] de las frases del catálogo base; las de un paquete llevan su id. */
internal const val BASE_CATALOG_SOURCE = "base"

/**
 * Fila de frase sembrada desde un `phrases-<idioma>.json` (ADR-0019). No lleva `source`: el texto de origen se
 * obtiene uniendo esta tabla consigo misma por `id`, con el `target` de la fila del idioma de origen.
 * [position] conserva el orden de catálogo del documento original: una consulta SQL no lo garantiza por sí sola.
 * [catalogSource] identifica el documento de procedencia y [catalogSourceOrder] su puesto en el catálogo (la base es
 * 0); el prefijo `catalog_` evita confundirlos con el texto de origen (`source`) del self-JOIN.
 */
@Entity(
    tableName = "catalog_phrase",
    primaryKeys = ["id", "target_locale"],
    indices = [Index(value = ["catalog_source", "target_locale"])],
)
data class CatalogPhraseEntity(
    val id: String,
    @ColumnInfo(name = "catalog_source")
    val catalogSource: String,
    @ColumnInfo(name = "catalog_source_order")
    val catalogSourceOrder: Int,
    @ColumnInfo(name = "target_locale")
    val targetLocale: String,
    val position: Int,
    val level: String,
    val topic: String,
    val target: String,
)
