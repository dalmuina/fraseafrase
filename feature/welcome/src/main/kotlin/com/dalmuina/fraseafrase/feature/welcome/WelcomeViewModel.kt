package com.dalmuina.fraseafrase.feature.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainAvailableLanguages
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SelectLanguageResult
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.welcome.CompleteWelcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Presentation of the welcome (ADR-0006). The page lives here so it survives activity recreation, while a
 * closed app starts again at the first one. Nothing is saved until the user starts.
 */
@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val obtainAvailableLanguages: ObtainAvailableLanguages,
    private val obtainSourceLanguage: ObtainSourceLanguage,
    private val obtainUserSettings: ObtainUserSettings,
    private val completeWelcome: CompleteWelcome,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WelcomeUiState())
    val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

    init {
        // Loaded on creation: the first query seeds the catalog while the user reads the explanation.
        viewModelScope.launch { loadOptions() }
    }

    fun onAction(action: WelcomeAction) {
        when (action) {
            WelcomeAction.Next -> movePage(1)
            WelcomeAction.Skip -> _uiState.update { it.copy(page = WelcomePage.Choose) }
            WelcomeAction.Back -> movePage(-1)
            is WelcomeAction.SelectLanguage -> selectLanguage(action.targetLocale)
            is WelcomeAction.SelectCefrLevel -> updateChoice { it.copy(cefrLevel = action.level) }
            WelcomeAction.Start -> start()
        }
    }

    private fun movePage(offset: Int) {
        _uiState.update { state ->
            state.copy(page = WelcomePage.entries.getOrElse(state.page.ordinal + offset) { state.page })
        }
    }

    private fun selectLanguage(targetLocale: LanguageTag) {
        viewModelScope.launch {
            val cefrLevel = obtainUserSettings(targetLocale).cefrLevel
            updateChoice { it.copy(selectedTargetLocale = targetLocale, cefrLevel = cefrLevel) }
        }
    }

    private fun start() {
        val choice = _uiState.value.choice as? WelcomeChoiceUiState.Ready ?: return
        val targetLocale = choice.selectedTargetLocale?.takeIf { choice.canStart } ?: return
        // Stays true after success, so a second tap cannot save again before the app leaves the welcome.
        updateChoice { it.copy(saving = true) }
        viewModelScope.launch {
            if (completeWelcome(targetLocale, choice.cefrLevel) == SelectLanguageResult.RejectedSourceLocale) {
                loadOptions()
            }
        }
    }

    private suspend fun loadOptions() {
        val sourceLocale = obtainSourceLanguage()
        val choice = WelcomeChoiceUiState.Ready(
            availableTargetLocales = obtainAvailableLanguages().filter { it != sourceLocale },
            selectedTargetLocale = null,
            cefrLevel = UserSettings.DEFAULT.cefrLevel,
        )
        _uiState.update { it.copy(choice = choice) }
    }

    private fun updateChoice(transform: (WelcomeChoiceUiState.Ready) -> WelcomeChoiceUiState.Ready) {
        _uiState.update { state ->
            val choice = state.choice as? WelcomeChoiceUiState.Ready ?: return@update state
            state.copy(choice = transform(choice))
        }
    }
}
