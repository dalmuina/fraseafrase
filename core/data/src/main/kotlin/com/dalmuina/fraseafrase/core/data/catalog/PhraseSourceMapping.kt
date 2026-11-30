package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.PackId

/**
 * Stored form of a [PhraseSource], shared by the catalog (`catalog_source` column) and the settings store: `base`
 * for the base catalog, the pack id otherwise.
 */
internal fun String.toPhraseSource(): PhraseSource =
    if (this == BASE_CATALOG_SOURCE) PhraseSource.Base else PhraseSource.Pack(PackId(this))

internal fun PhraseSource.toStoredValue(): String = when (this) {
    PhraseSource.Base -> BASE_CATALOG_SOURCE
    is PhraseSource.Pack -> id.value
}
