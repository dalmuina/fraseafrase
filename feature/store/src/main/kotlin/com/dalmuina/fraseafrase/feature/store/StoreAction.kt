package com.dalmuina.fraseafrase.feature.store

import com.dalmuina.fraseafrase.core.domain.purchases.PackId

sealed interface StoreAction {
    data class ToggleSelection(val id: PackId) : StoreAction
    data object SelectAllLocked : StoreAction
    data class ToggleSamples(val id: PackId) : StoreAction
    data object Purchase : StoreAction
    data object MessageShown : StoreAction
}
