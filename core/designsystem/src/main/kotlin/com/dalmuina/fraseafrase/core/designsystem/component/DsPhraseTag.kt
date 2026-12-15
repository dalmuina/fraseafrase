package com.dalmuina.fraseafrase.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.dalmuina.fraseafrase.core.designsystem.R
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme

/** Mark for a phrase that has not been practiced yet (add-pack-indicators, design D2). */
@Composable
fun DsNewPhraseBadge(modifier: Modifier = Modifier) {
    PhraseTag(
        iconRes = R.drawable.ic_new_phrase,
        label = stringResource(R.string.ds_new_phrase_badge),
        container = MaterialTheme.colorScheme.tertiaryContainer,
        content = MaterialTheme.colorScheme.onTertiaryContainer,
        iconTestTag = "ds-new-phrase-badge-icon",
        modifier = modifier
    )
}

/**
 * Mark for a phrase that comes from a phrase pack, showing the pack [name] already resolved in the interface
 * language (show-pack-name-in-badge, design D3). The icon is described as "Pack" for screen readers.
 */
@Composable
fun DsPackBadge(name: String, modifier: Modifier = Modifier) {
    PhraseTag(
        iconRes = R.drawable.ic_pack,
        label = name,
        iconDescription = stringResource(R.string.ds_pack_badge),
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
        iconTestTag = "ds-pack-badge-icon",
        modifier = modifier
    )
}

@Suppress("LongParameterList")
@Composable
private fun PhraseTag(
    @DrawableRes iconRes: Int,
    label: String,
    container: Color,
    content: Color,
    iconTestTag: String,
    modifier: Modifier = Modifier,
    iconDescription: String? = null
) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.extraSmall, color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = AppTheme.spacing.xs, vertical = AppTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = iconDescription,
                modifier = Modifier.size(AppTheme.spacing.m).testTag(iconTestTag)
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@PreviewLightDark
@Composable
private fun DsPhraseTagPreview() {
    AppTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
            DsNewPhraseBadge()
            DsPackBadge(name = "Viajes")
        }
    }
}
