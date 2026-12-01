package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository

/** Fake of [PackRepository]: [packs] returns [registeredPacks], by default none. */
class FakePackRepository(var registeredPacks: List<Pack> = emptyList()) : PackRepository {

    override suspend fun packs(): List<Pack> = registeredPacks
}
