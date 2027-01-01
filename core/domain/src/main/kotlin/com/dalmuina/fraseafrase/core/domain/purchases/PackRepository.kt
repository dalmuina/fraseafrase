package com.dalmuina.fraseafrase.core.domain.purchases

/** Registry of the phrase packs shipped with the app. */
interface PackRepository {

    /** Every registered pack, in registry order. */
    suspend fun packs(): List<Pack>
}
