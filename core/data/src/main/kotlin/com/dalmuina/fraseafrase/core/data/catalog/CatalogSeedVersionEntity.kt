package com.dalmuina.fraseafrase.core.data.catalog

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/**
 * Stores the SHA-256 hash of the JSON document already seeded for each catalog source and language (ADR-0028). A
 * missing row for that pair means "never seeded": the first seeding always runs.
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
