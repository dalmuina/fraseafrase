package com.dalmuina.fraseafrase.feature.store

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.store.PackSample
import com.dalmuina.fraseafrase.core.domain.store.StorePack
import com.dalmuina.fraseafrase.core.domain.store.StorePackStatus
import java.util.Locale
import com.dalmuina.fraseafrase.core.designsystem.R as DesignSystemR

/**
 * Card of a pack: name, description, how it is offered and its foldable samples. Without purchases available, a
 * locked pack shows no sale information at all.
 */
@Composable
internal fun StorePackCard(
    pack: StorePack,
    isSelected: Boolean,
    isExpanded: Boolean,
    purchasesAvailable: Boolean,
    locale: Locale,
    onToggleSelection: () -> Unit,
    onToggleSamples: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tag = "store-pack-${pack.id.value}"
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.m),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        ) {
            PackHeader(
                pack = pack,
                isSelected = isSelected,
                purchasesAvailable = purchasesAvailable,
                locale = locale,
                onToggleSelection = onToggleSelection,
                tag = tag,
            )
            Text(
                text = pack.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PackStatusLabel(status = pack.status, purchasesAvailable = purchasesAvailable, tag = "$tag-status")
            TextButton(
                onClick = onToggleSamples,
                modifier = Modifier.testTag("$tag-samples-toggle"),
                // No inner padding, so the label lines up with the description above it.
                contentPadding = PaddingValues(),
            ) {
                Text(
                    text = stringResource(
                        if (isExpanded) R.string.store_samples_hide else R.string.store_samples_show,
                    ),
                )
            }
            if (isExpanded) {
                val levelWidth = levelColumnWidth()
                pack.samples.forEach { SampleRow(sample = it, levelWidth = levelWidth) }
            }
        }
    }
}

/** Name of the pack and, while it is for sale, its price and selection box. */
@Composable
private fun PackHeader(
    pack: StorePack,
    isSelected: Boolean,
    purchasesAvailable: Boolean,
    locale: Locale,
    onToggleSelection: () -> Unit,
    tag: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = pack.name,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        val status = pack.status
        if (status is StorePackStatus.ForSale && purchasesAvailable) {
            Text(
                text = status.price.formatted(locale),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("$tag-price"),
            )
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelection() },
                modifier = Modifier
                    .testTag("$tag-checkbox")
                    .semantics { contentDescription = pack.name },
            )
        }
    }
}

/** Text of a pack that cannot be selected; bought and pending packs also carry their own icon. */
@Composable
private fun PackStatusLabel(status: StorePackStatus, purchasesAvailable: Boolean, tag: String) {
    when (status) {
        StorePackStatus.Owned -> IconStatus(
            icon = DesignSystemR.drawable.ic_check,
            text = R.string.store_owned,
            color = MaterialTheme.colorScheme.primary,
            tag = tag,
        )
        StorePackStatus.Pending -> IconStatus(
            icon = DesignSystemR.drawable.ic_pending,
            text = R.string.store_pending,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            tag = tag,
        )
        StorePackStatus.NotForSale -> if (purchasesAvailable) {
            Text(
                text = stringResource(R.string.store_not_available),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(tag),
            )
        }
        is StorePackStatus.ForSale -> Unit
    }
}

@Composable
private fun IconStatus(
    @DrawableRes icon: Int,
    @StringRes text: Int,
    color: Color,
    tag: String,
) {
    Row(
        modifier = Modifier
            .testTag(tag)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.testTag("$tag-icon"),
        )
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

/** Width of the widest CEFR level label, so the sample texts start at the same place whatever their level. */
@Composable
private fun levelColumnWidth(): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val widest = remember(measurer, style) {
        CefrLevel.entries.maxOf { measurer.measure(it.name, style).size.width }
    }
    return with(LocalDensity.current) { widest.toDp() }
}

@Composable
private fun SampleRow(sample: PackSample, levelWidth: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s)) {
        Text(
            text = sample.level.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(levelWidth),
        )
        Column {
            Text(text = sample.target, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = sample.source,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
