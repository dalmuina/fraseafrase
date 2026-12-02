package com.dalmuina.fraseafrase.feature.store

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.dalmuina.fraseafrase.core.designsystem.component.DsInfoBanner
import com.dalmuina.fraseafrase.core.designsystem.component.DsInfoBannerSegment
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import java.util.Locale
import com.dalmuina.fraseafrase.core.designsystem.R as DesignSystemR

/**
 * Stateless pack store screen (ADR-0006): paints [uiState] and forwards the actions with [onAction]. Prices follow
 * the interface language. It does not handle window insets: its host does.
 */
@Composable
internal fun StoreScreen(
    uiState: StoreUiState,
    onAction: (StoreAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        StoreTopBar(onBack = onBack)
        when (uiState) {
            StoreUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            is StoreUiState.Loaded -> LoadedContent(state = uiState, onAction = onAction)
        }
    }
}

@Composable
private fun StoreTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.spacing.s, vertical = AppTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("store-back")) {
            Icon(
                painter = painterResource(DesignSystemR.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.store_back),
            )
        }
        Text(
            text = stringResource(R.string.store_title),
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

@Composable
private fun LoadedContent(
    state: StoreUiState.Loaded,
    onAction: (StoreAction) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbarHostState, onShown = { onAction(StoreAction.MessageShown) })

    Column(modifier = Modifier.fillMaxSize()) {
        PackList(
            state = state,
            locale = locale,
            onAction = onAction,
            modifier = Modifier.weight(1f),
        )
        SnackbarHost(hostState = snackbarHostState)
        if (state.purchasesAvailable) {
            PurchaseSummary(
                total = state.total,
                locale = locale,
                canPurchase = state.canPurchase,
                onPurchase = { onAction(StoreAction.Purchase) },
            )
        }
    }
}

/** Shows the one-off [message] and reports it once the snackbar is gone. */
@Composable
private fun MessageEffect(
    message: StoreMessage?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val text = when (message) {
        StoreMessage.Unlocked -> stringResource(R.string.store_message_unlocked)
        StoreMessage.Pending -> stringResource(R.string.store_message_pending)
        StoreMessage.AlreadyOwned -> stringResource(R.string.store_message_already_owned)
        StoreMessage.Error -> stringResource(R.string.store_message_error)
        null -> null
    }
    LaunchedEffect(message) {
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            onShown()
        }
    }
}

@Composable
private fun PackList(
    state: StoreUiState.Loaded,
    locale: Locale,
    onAction: (StoreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(AppTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m),
    ) {
        if (!state.purchasesAvailable) {
            item { UnavailableBanner() }
        }
        if (state.canSelectAll) {
            item {
                TextButton(
                    onClick = { onAction(StoreAction.SelectAllLocked) },
                    modifier = Modifier.testTag("store-select-all"),
                ) {
                    Text(text = stringResource(R.string.store_select_all))
                }
            }
        }
        items(state.packs, key = { it.id.value }) { pack ->
            StorePackCard(
                pack = pack,
                isSelected = pack.id in state.selection,
                isExpanded = pack.id in state.expanded,
                purchasesAvailable = state.purchasesAvailable,
                locale = locale,
                onToggleSelection = { onAction(StoreAction.ToggleSelection(pack.id)) },
                onToggleSamples = { onAction(StoreAction.ToggleSamples(pack.id)) },
            )
        }
    }
}

@Composable
private fun UnavailableBanner() {
    DsInfoBanner(
        icon = Icons.Default.Info,
        iconContentDescription = null,
        segments = listOf(DsInfoBannerSegment(stringResource(R.string.store_unavailable))),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store-unavailable-banner"),
    )
}

/**
 * Total of the selection and the purchase button. When nothing is for sale the total gives way to a line that
 * explains why the button stays disabled.
 */
@Composable
private fun PurchaseSummary(
    total: Price?,
    locale: Locale,
    canPurchase: Boolean,
    onPurchase: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AppTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
    ) {
        if (total != null) {
            Text(
                text = stringResource(R.string.store_total, total.formatted(locale)),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("store-total"),
            )
        } else {
            Text(
                text = stringResource(R.string.store_nothing_for_sale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("store-nothing-for-sale"),
            )
        }
        Button(
            onClick = onPurchase,
            enabled = canPurchase,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("store-purchase"),
        ) {
            Text(text = stringResource(R.string.store_purchase))
        }
    }
}
