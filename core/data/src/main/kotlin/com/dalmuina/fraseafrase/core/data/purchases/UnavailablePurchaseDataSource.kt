package com.dalmuina.fraseafrase.core.data.purchases

import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.OffersResult
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/**
 * Purchase implementation for the publication build until Play Billing is integrated (B4).
 *
 * It is stateless: no pack is ever unlocked or pending, and every offer and purchase reports
 * that purchases are unavailable. It is replaced by the Play implementation in B4.
 */
class UnavailablePurchaseDataSource @Inject constructor() : EntitlementRepository, PurchaseRepository {

    override val entitlements: Flow<Entitlements> = flowOf(Entitlements.NONE)

    /** Nothing to reconcile: the entitlements stay empty. */
    override suspend fun refresh() = Unit

    override suspend fun offers(packIds: Set<PackId>): OffersResult = OffersResult.PurchasesUnavailable

    override suspend fun purchase(packIds: Set<PackId>): PurchaseResult = PurchaseResult.PurchasesUnavailable
}
