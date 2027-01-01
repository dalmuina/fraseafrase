package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * Purchase offer of a pack with its price.
 */
data class PackOffer(
    val packId: PackId,
    val price: Price,
)
