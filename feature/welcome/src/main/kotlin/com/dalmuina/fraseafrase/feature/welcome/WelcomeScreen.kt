package com.dalmuina.fraseafrase.feature.welcome

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.dalmuina.fraseafrase.core.designsystem.component.DsLanguageOptions
import com.dalmuina.fraseafrase.core.designsystem.component.DsSegmentedOptions
import com.dalmuina.fraseafrase.core.designsystem.component.dsLanguageOption
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag

/** Stateless welcome (ADR-0006): two explanation pages and the choice of target language and level. */
@Composable
fun WelcomeScreen(uiState: WelcomeUiState, onAction: (WelcomeAction) -> Unit, modifier: Modifier = Modifier) {
    when (uiState.page) {
        WelcomePage.Translate -> TranslatePage(actions = { NextAndSkip(onAction) }, modifier = modifier)
        WelcomePage.LevelUp -> LevelUpPage(actions = { NextAndSkip(onAction) }, modifier = modifier)
        WelcomePage.Choose -> ChoosePage(choice = uiState.choice, onAction = onAction, modifier = modifier)
    }
}

@Composable
private fun NextAndSkip(onAction: (WelcomeAction) -> Unit) {
    PageButton(text = stringResource(R.string.welcome_next), onClick = { onAction(WelcomeAction.Next) })
    TextButton(onClick = { onAction(WelcomeAction.Skip) }, modifier = Modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.welcome_skip))
    }
}

@Composable
private fun ChoosePage(choice: WelcomeChoiceUiState, onAction: (WelcomeAction) -> Unit, modifier: Modifier = Modifier) {
    val ready = choice as? WelcomeChoiceUiState.Ready
    PageLayout(
        actions = {
            PageButton(
                text = stringResource(R.string.welcome_start),
                onClick = { onAction(WelcomeAction.Start) },
                enabled = ready?.canStart == true,
            )
        },
        modifier = modifier,
    ) {
        PageHeading(
            title = stringResource(R.string.welcome_choose_title),
            body = stringResource(R.string.welcome_choose_body),
        )
        if (ready == null) {
            CircularProgressIndicator()
        } else {
            LanguageChoice(ready = ready, onAction = onAction)
            if (ready.selectedTargetLocale != null) {
                CefrLevelChoice(selectedLevel = ready.cefrLevel, onAction = onAction)
            }
        }
    }
}

@Composable
private fun LanguageChoice(ready: WelcomeChoiceUiState.Ready, onAction: (WelcomeAction) -> Unit) {
    Text(text = stringResource(R.string.welcome_language_label), style = MaterialTheme.typography.titleMedium)
    DsLanguageOptions(
        options = ready.availableTargetLocales.map { dsLanguageOption(it.value) },
        selectedCode = ready.selectedTargetLocale?.value,
        onSelect = { onAction(WelcomeAction.SelectLanguage(LanguageTag(it))) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = stringResource(R.string.welcome_language_placeholder),
    )
}

@Composable
private fun CefrLevelChoice(selectedLevel: CefrLevel, onAction: (WelcomeAction) -> Unit) {
    Text(text = stringResource(R.string.welcome_cefr_level_label), style = MaterialTheme.typography.titleMedium)
    DsSegmentedOptions(
        options = CefrLevel.entries.map { it.name },
        selected = selectedLevel.name,
        onSelect = { onAction(WelcomeAction.SelectCefrLevel(CefrLevel.valueOf(it))) },
    )
}

@Composable
private fun WelcomePreview(page: WelcomePage) {
    val choice = WelcomeChoiceUiState.Ready(
        availableTargetLocales = listOf(LanguageTag("de-DE"), LanguageTag("pt-PT")),
        selectedTargetLocale = LanguageTag("pt-PT"),
        cefrLevel = CefrLevel.A1,
    )
    AppTheme {
        Surface {
            WelcomeScreen(uiState = WelcomeUiState(page, choice), onAction = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun TranslatePagePreview() = WelcomePreview(WelcomePage.Translate)

@PreviewLightDark
@Composable
private fun LevelUpPagePreview() = WelcomePreview(WelcomePage.LevelUp)

@PreviewLightDark
@Composable
private fun ChoosePagePreview() = WelcomePreview(WelcomePage.Choose)
