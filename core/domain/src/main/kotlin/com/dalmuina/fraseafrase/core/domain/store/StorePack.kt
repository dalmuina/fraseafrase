package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackId

/** A registered pack as shown in the store. */
data class StorePack(
    val id: PackId,
    val name: String,
    val description: String,
    val samples: List<PackSample>,
    val status: StorePackStatus,
)
