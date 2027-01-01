package com.dalmuina.fraseafrase.feature.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme

/**
 * "How it works", opened from Settings: the two explanation pages of the welcome, without the choice. It has
 * no data, so the page is local interface state (design D4). [onClose] goes back to Settings.
 */
@Composable
fun HowItWorksRoute(onClose: () -> Unit, modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableStateOf(WelcomePage.Translate) }

    BackHandler {
        if (page == WelcomePage.Translate) onClose() else page = WelcomePage.Translate
    }
    HowItWorksScreen(
        page = page,
        onNext = { page = WelcomePage.LevelUp },
        onClose = onClose,
        modifier = modifier,
    )
}

@Composable
private fun HowItWorksScreen(
    page: WelcomePage,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (page == WelcomePage.Translate) {
        TranslatePage(
            actions = { PageButton(text = stringResource(R.string.welcome_next), onClick = onNext) },
            modifier = modifier,
        )
    } else {
        LevelUpPage(
            actions = { PageButton(text = stringResource(R.string.welcome_done), onClick = onClose) },
            modifier = modifier,
        )
    }
}

@PreviewLightDark
@Composable
private fun HowItWorksScreenPreview() {
    AppTheme {
        Surface {
            HowItWorksScreen(page = WelcomePage.LevelUp, onNext = {}, onClose = {})
        }
    }
}
