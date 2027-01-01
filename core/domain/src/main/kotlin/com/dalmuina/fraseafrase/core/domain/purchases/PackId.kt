package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * Identifier of a paid phrase pack. The base block (`0000`) is not a pack.
 */
@JvmInline
value class PackId(val value: String) {
    init {
        require(value.isNotBlank()) { "PackId must not be blank" }
    }
}
