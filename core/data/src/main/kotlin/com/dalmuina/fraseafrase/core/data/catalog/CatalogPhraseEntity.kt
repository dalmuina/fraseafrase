package com.dalmuina.fraseafrase.core.data.catalog

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index

/** [CatalogPhraseEntity.catalogSource] of the base catalog phrases; pack phrases carry their pack id. */
internal const val BASE_CATALOG_SOURCE = "base"

/**
 * Phrase row seeded from a `phrases-<language>.json` (ADR-0019). It has no `source`: the source text is obtained by
 * joining this table with itself by `id`, using the `target` of the source language row.
 * [position] keeps the catalog order of the original document: a SQL query does not guarantee it by itself.
 * [catalogSource] identifies the source document and [catalogSourceOrder] its place in the catalog (the base is 0);
 * the `catalog_` prefix avoids confusion with the source text (`source`) of the self-JOIN.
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
    val revision: Int,
    val romanization: String? = null,
)
