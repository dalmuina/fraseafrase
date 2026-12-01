package com.dalmuina.fraseafrase.feature.store

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.store.PackSample
import com.dalmuina.fraseafrase.core.domain.store.StorePack
import com.dalmuina.fraseafrase.core.domain.store.StorePackStatus

private val PreviewPrice = Price(amountMicros = 990_000, currencyCode = "EUR")

// Preview-only data. It is @Composable, without composing anything, so that Kover's UI exclusion also covers it.
@Composable
private fun previewPacks() = listOf(
    previewPack("travel", "Viajes", StorePackStatus.ForSale(PreviewPrice)),
    previewPack("work", "Trabajo", StorePackStatus.Owned),
    previewPack("food", "Comida", StorePackStatus.Pending),
    previewPack("health", "Salud", StorePackStatus.NotForSale),
)

@Composable
private fun previewPack(id: String, name: String, status: StorePackStatus) = StorePack(
    id = PackId(id),
    name = name,
    description = "Frases para el día a día.",
    samples = listOf(PackSample(CefrLevel.A1, "Onde fica a estação?", "¿Dónde está la estación?")),
    status = status,
)

@Composable
private fun StorePreview(uiState: StoreUiState) {
    AppTheme {
        Surface {
            StoreScreen(uiState = uiState, onAction = {}, onBack = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun StoreScreenLoadingPreview() {
    StorePreview(StoreUiState.Loading)
}

@PreviewLightDark
@Composable
private fun StoreScreenLoadedPreview() {
    StorePreview(
        StoreUiState.Loaded(
            packs = previewPacks(),
            purchasesAvailable = true,
            selection = setOf(PackId("travel")),
            expanded = setOf(PackId("travel")),
            total = PreviewPrice,
        ),
    )
}

@PreviewLightDark
@Composable
private fun StoreScreenPurchasesUnavailablePreview() {
    StorePreview(
        StoreUiState.Loaded(
            packs = previewPacks().drop(1),
            purchasesAvailable = false,
        ),
    )
}
