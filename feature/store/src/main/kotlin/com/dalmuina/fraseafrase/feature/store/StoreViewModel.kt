package com.dalmuina.fraseafrase.feature.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PurchaseResult
import com.dalmuina.fraseafrase.core.domain.store.ObtainStoreCatalog
import com.dalmuina.fraseafrase.core.domain.store.PurchasePacks
import com.dalmuina.fraseafrase.core.domain.store.StoreCatalog
import com.dalmuina.fraseafrase.core.domain.store.StorePack
import com.dalmuina.fraseafrase.core.domain.store.StorePackStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Presentation of the pack store (ADR-0006). The selection only ever holds packs that are for sale, and a single
 * purchase can be in progress. Once a purchase reports that purchases are unavailable, nothing is for sale until
 * the store is closed.
 */
@HiltViewModel
class StoreViewModel @Inject constructor(
    obtainStoreCatalog: ObtainStoreCatalog,
    private val purchasePacks: PurchasePacks,
) : ViewModel() {

    private val _uiState = MutableStateFlow<StoreUiState>(StoreUiState.Loading)
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    private var purchasesUnavailableByPurchase = false

    init {
        viewModelScope.launch {
            obtainStoreCatalog().collect(::show)
        }
    }

    fun onAction(action: StoreAction) {
        when (action) {
            is StoreAction.ToggleSelection -> updateLoaded { it.copy(selection = it.selection.toggle(action.id)) }
            StoreAction.SelectAllLocked -> updateLoaded { it.copy(selection = it.forSale()) }
            is StoreAction.ToggleSamples -> updateLoaded { it.copy(expanded = it.expanded.toggle(action.id)) }
            StoreAction.Purchase -> purchase()
            StoreAction.MessageShown -> updateLoaded { it.copy(message = null) }
        }
    }

    private fun show(catalog: StoreCatalog) {
        _uiState.update { current ->
            val loaded = (current as? StoreUiState.Loaded)
                ?.copy(packs = catalog.packs, purchasesAvailable = catalog.purchasesAvailable)
                ?: StoreUiState.Loaded(catalog.packs, catalog.purchasesAvailable)
            loaded.normalized()
        }
    }

    private fun purchase() {
        val current = _uiState.value as? StoreUiState.Loaded ?: return
        if (!current.canPurchase) return
        updateLoaded { it.copy(isPurchasing = true) }
        viewModelScope.launch {
            val result = purchasePacks(current.selection)
            if (result == PurchaseResult.PurchasesUnavailable) purchasesUnavailableByPurchase = true
            updateLoaded { it.afterPurchase(result) }
        }
    }

    private fun StoreUiState.Loaded.afterPurchase(result: PurchaseResult): StoreUiState.Loaded {
        val finished = copy(isPurchasing = false)
        return when (result) {
            is PurchaseResult.Completed -> finished.copy(selection = emptySet(), message = StoreMessage.Unlocked)
            is PurchaseResult.Pending -> finished.copy(selection = emptySet(), message = StoreMessage.Pending)
            PurchaseResult.AlreadyOwned -> finished.copy(message = StoreMessage.AlreadyOwned)
            PurchaseResult.Error -> finished.copy(message = StoreMessage.Error)
            // Normalizing the state drops the selection once nothing is for sale.
            PurchaseResult.Cancelled, PurchaseResult.PurchasesUnavailable -> finished
        }
    }

    private fun updateLoaded(transform: (StoreUiState.Loaded) -> StoreUiState.Loaded) {
        _uiState.update { current ->
            if (current is StoreUiState.Loaded) transform(current).normalized() else current
        }
    }

    /** Withdraws the sale if needed, drops from the selection whatever is not for sale and recomputes the total. */
    private fun StoreUiState.Loaded.normalized(): StoreUiState.Loaded {
        val state = if (purchasesUnavailableByPurchase) withoutSale() else this
        val pruned = state.selection intersect state.forSale()
        return state.copy(
            selection = pruned,
            total = StoreCatalog(state.packs, state.purchasesAvailable).totalOf(pruned),
        )
    }

    private fun StoreUiState.Loaded.withoutSale(): StoreUiState.Loaded =
        copy(packs = packs.map { it.withoutSale() }, purchasesAvailable = false)

    private fun StorePack.withoutSale(): StorePack =
        if (status is StorePackStatus.ForSale) copy(status = StorePackStatus.NotForSale) else this

    private fun StoreUiState.Loaded.forSale(): Set<PackId> =
        packs.filter { it.status is StorePackStatus.ForSale }.map { it.id }.toSet()

    private fun Set<PackId>.toggle(id: PackId): Set<PackId> = if (id in this) this - id else this + id
}
