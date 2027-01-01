package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import javax.inject.Inject

/** Whether the app ships any phrase pack, that is, whether there is a store to show. */
class HasRegisteredPacks @Inject constructor(
    private val packRepository: PackRepository,
) {

    suspend operator fun invoke(): Boolean = packRepository.packs().isNotEmpty()
}
