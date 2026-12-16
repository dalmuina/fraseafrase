package com.dalmuina.fraseafrase.feature.welcome

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag

data class WelcomeUiState(
    val page: WelcomePage = WelcomePage.Translate,
    val choice: WelcomeChoiceUiState = WelcomeChoiceUiState.Loading,
)

/** State of the choice page: target language and CEFR level. */
sealed interface WelcomeChoiceUiState {

    data object Loading : WelcomeChoiceUiState

    data class Ready(
        val availableTargetLocales: List<LanguageTag>,
        val selectedTargetLocale: LanguageTag?,
        val cefrLevel: CefrLevel,
        val saving: Boolean = false,
    ) : WelcomeChoiceUiState {
        val canStart: Boolean get() = selectedTargetLocale != null && !saving
    }
}
