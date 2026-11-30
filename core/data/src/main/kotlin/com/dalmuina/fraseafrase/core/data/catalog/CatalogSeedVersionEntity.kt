package com.dalmuina.fraseafrase.core.data.catalog

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/**
 * Registra la huella SHA-256 del documento JSON ya sembrado de cada fuente de catálogo e idioma (ADR-0028). La
 * ausencia de una fila para ese par equivale a "nunca sembrado": la primera siembra siempre se ejecuta.
 */
@Entity(
    tableName = "catalog_seed_version",
    primaryKeys = ["catalog_source", "target_locale"],
)
data class CatalogSeedVersionEntity(
    @ColumnInfo(name = "catalog_source")
    val catalogSource: String,
    @ColumnInfo(name = "target_locale")
    val targetLocale: String,
    @ColumnInfo(name = "content_hash")
    val contentHash: String,
)
