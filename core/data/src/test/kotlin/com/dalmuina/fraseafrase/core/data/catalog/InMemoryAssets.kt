package com.dalmuina.fraseafrase.core.data.catalog

/** [PackagedCatalogDocuments] over in-memory assets: [assets] maps each full path to its text. */
internal fun inMemoryPackagedDocuments(assets: Map<String, String>) = PackagedCatalogDocuments(
    list = { dir ->
        assets.keys.filter { it.startsWith("$dir/") }
            .map { it.removePrefix("$dir/").substringBefore('/') }
            .distinct()
    },
    read = assets::get,
)
