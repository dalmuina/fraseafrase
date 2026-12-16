package com.dalmuina.fraseafrase.feature.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.dalmuina.fraseafrase.core.designsystem.component.DsLevelBadge
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.designsystem.R as DesignSystemR

/** Ranks shown as the picture of the second page; level 0 means "no rank yet". */
private val RankLevels = 1..5

/** Full-screen page whose [content] scrolls while the [actions] stay at the bottom (design D4). */
@Composable
internal fun PageLayout(
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppTheme.spacing.l),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m, Alignment.CenterVertically),
            content = content,
        )
        actions()
    }
}

/** Main button of a page. */
@Composable
internal fun PageButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.dimensions.primaryActionHeight),
    ) {
        Text(text = text)
    }
}

/** Centered title and text of a page. */
@Composable
internal fun PageHeading(title: String, body: String) {
    Text(text = title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Text(text = body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
}

/** Page of the explanation shared by the welcome and "How it works": picture, title and text. */
@Composable
private fun ExplanationPage(
    title: String,
    body: String,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    image: @Composable () -> Unit,
) {
    PageLayout(actions = actions, modifier = modifier) {
        image()
        PageHeading(title = title, body = body)
    }
}

/** How to practise. */
@Composable
internal fun TranslatePage(actions: @Composable ColumnScope.() -> Unit, modifier: Modifier = Modifier) {
    ExplanationPage(
        title = stringResource(R.string.welcome_translate_title),
        body = stringResource(R.string.welcome_translate_body),
        actions = actions,
        modifier = modifier,
    ) {
        Image(
            painter = painterResource(DesignSystemR.drawable.ic_loro_feliz),
            contentDescription = null,
            modifier = Modifier.clip(MaterialTheme.shapes.large),
        )
    }
}

/** How to rank up. */
@Composable
internal fun LevelUpPage(actions: @Composable ColumnScope.() -> Unit, modifier: Modifier = Modifier) {
    ExplanationPage(
        title = stringResource(R.string.welcome_level_title),
        body = stringResource(R.string.welcome_level_body),
        actions = actions,
        modifier = modifier,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.m, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        ) {
            RankLevels.forEach { level -> DsLevelBadge(level = level) }
        }
    }
}
