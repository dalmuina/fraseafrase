package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterOption

/**
 * Card of the phrase source filter, with one row per option. The whole row is the toggleable control, so that its
 * name and state are announced together; the switch of the only active source is disabled.
 */
@Composable
internal fun SourcesCard(
    options: List<SourceFilterOption>,
    onToggleSource: (PhraseSource, Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        // ListItem already insets its content by spacing.m horizontally and spacing.s vertically: s + m matches the
        // spacing.l of the other cards on the sides, and m + s at the bottom.
        Column(
            modifier = Modifier.padding(
                start = AppTheme.spacing.s,
                end = AppTheme.spacing.s,
                top = AppTheme.spacing.l,
                bottom = AppTheme.spacing.m,
            ),
        ) {
            Text(
                text = stringResource(R.string.settings_sources_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.m),
            )
            options.forEach { option -> SourceRow(option = option, onToggleSource = onToggleSource) }
        }
    }
}

@Composable
private fun SourceRow(
    option: SourceFilterOption,
    onToggleSource: (PhraseSource, Boolean) -> Unit,
) {
    val enabled = option.canDeactivate || !option.isActive
    val testTagSuffix = when (val source = option.source) {
        PhraseSource.Base -> "base"
        is PhraseSource.Pack -> source.id.value
    }
    ListItem(
        headlineContent = { Text(text = option.packName ?: stringResource(R.string.settings_sources_base)) },
        supportingContent = if (enabled) {
            null
        } else {
            { Text(text = stringResource(R.string.settings_sources_last_active)) }
        },
        trailingContent = {
            Switch(
                checked = option.isActive,
                onCheckedChange = null,
                enabled = enabled,
                colors = lockedSwitchColors(),
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
            supportingColor = AppColors.TextSecondary,
        ),
        modifier = Modifier
            .testTag("source_switch_$testTagSuffix")
            .toggleable(
                value = option.isActive,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { onToggleSource(option.source, it) },
            ),
    )
}

/**
 * The only active source is locked on: its disabled switch keeps the checked colors, so that it still reads as
 * active instead of the grey disabled look (B6b finding 8).
 */
@Composable
private fun lockedSwitchColors() = SwitchDefaults.colors(
    disabledCheckedThumbColor = MaterialTheme.colorScheme.onPrimary,
    disabledCheckedTrackColor = MaterialTheme.colorScheme.primary,
    disabledCheckedBorderColor = MaterialTheme.colorScheme.primary,
    disabledCheckedIconColor = MaterialTheme.colorScheme.primary,
)
