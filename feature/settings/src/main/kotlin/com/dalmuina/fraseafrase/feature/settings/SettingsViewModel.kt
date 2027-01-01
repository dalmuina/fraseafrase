package com.dalmuina.fraseafrase.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainAvailableLanguages
import com.dalmuina.fraseafrase.core.domain.settings.SelectActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SelectLanguageResult
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Presentación de los ajustes (ADR-0006). Lee los ajustes al iniciar y solo depende de casos de uso. Desde
 * `remove-settings-save-button` (design D3), cada edición válida se autoguarda de inmediato: decidir si hay
 * que recomponer la tanda activa deja de ser responsabilidad de esta pantalla, ocurre al obtener la tanda
 * activa (`practice-persistence`).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userSettings: UserSettingsUseCases,
    private val obtainActiveLanguage: ObtainActiveLanguage,
    private val obtainAvailableLanguages: ObtainAvailableLanguages,
    private val selectActiveLanguage: SelectActiveLanguage,
    private val obtainSourceLanguage: ObtainSourceLanguage,
    private val sourceFilter: SourceFilterUseCases,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val initialLoad = viewModelScope.launch { reload() }

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.Resume -> resume()
            is SettingsAction.SelectLanguage -> selectLanguage(action.targetLocale)
            is SettingsAction.SelectCefrLevel -> selectCefrLevel(action.level)
            is SettingsAction.ChangeBatchSizeText -> changeBatchSizeText(action.text)
            is SettingsAction.ToggleSource -> toggleSource(action.source, action.active)
            is SettingsAction.ToggleReminder -> changeReminder { it.copy(enabled = action.enabled) }
            is SettingsAction.ChangeReminderTime -> changeReminder { it.copy(time = action.time) }
        }
    }

    /**
     * Cambia el idioma destino mostrado, carga sus propios ajustes y lo activa de inmediato (spec: "Elegir un
     * idioma destino lo activa de inmediato"), sin esperar a que el usuario salga de la pantalla.
     */
    private fun selectLanguage(targetLocale: LanguageTag) {
        viewModelScope.launch {
            val settings = userSettings.obtain(targetLocale)
            if (selectActiveLanguage(targetLocale) == SelectLanguageResult.RejectedSourceLocale) {
                // The chosen language became the source language: refresh the options, keep the active target.
                reload()
                return@launch
            }
            val current = _uiState.value as? SettingsUiState.Loaded ?: return@launch
            _uiState.value = current.copy(
                activeTargetLocale = targetLocale,
                cefrLevel = settings.cefrLevel,
                batchSizeText = settings.batchSize.value.toString(),
                isBatchSizeValid = true,
            )
        }
    }

    /** Elige un nivel CEFR y lo autoguarda de inmediato para el idioma destino mostrado (spec: "Guardado de los
     * ajustes editados"). */
    private fun selectCefrLevel(level: CefrLevel) {
        val state = _uiState.value as? SettingsUiState.Loaded ?: return
        _uiState.value = state.copy(cefrLevel = level)
        saveIfValid(state.activeTargetLocale, level, state.batchSizeText)
    }

    /** Cambia el texto en edición del tamaño de tanda y, si es válido, lo autoguarda de inmediato. */
    private fun changeBatchSizeText(text: String) {
        val state = _uiState.value as? SettingsUiState.Loaded ?: return
        _uiState.value = state.copy(batchSizeText = text, isBatchSizeValid = text.isValidBatchSize())
        saveIfValid(state.activeTargetLocale, state.cefrLevel, text)
    }

    /**
     * Guarda el cambio de una fuente y relee las opciones, sin actualización optimista: lo mostrado es siempre lo
     * guardado, también cuando se rechaza desactivar la única fuente activa.
     */
    private fun toggleSource(source: PhraseSource, active: Boolean) {
        viewModelScope.launch {
            sourceFilter.setActive(source, active)
            readSourceOptions()
        }
    }

    /** Shows the change at once, saves it and reads again whether the system allows notifications. */
    private fun changeReminder(change: (StudyReminder) -> StudyReminder) {
        val state = _uiState.value as? SettingsUiState.Loaded ?: return
        val reminder = change(state.reminder)
        _uiState.value = state.copy(
            reminder = reminder,
            notificationsBlocked = reminder.enabled && state.notificationsBlocked,
        )
        viewModelScope.launch {
            userSettings.saveReminder(reminder)
            _uiState.updateNotificationsBlocked(userSettings.obtainReminder().canNotify)
        }
    }

    /** Espera a la carga inicial: si no, esta podría publicar después unas fuentes leídas antes del cambio. */
    private fun resume() {
        viewModelScope.launch {
            initialLoad.join()
            readSourceOptions()
            _uiState.updateNotificationsBlocked(userSettings.obtainReminder().canNotify)
        }
    }

    /** Relee solo las fuentes, sin tocar el resto del estado (el texto de N en edición se conserva). */
    private suspend fun readSourceOptions() {
        val sourceOptions = sourceFilter.obtainOptions()
        val current = _uiState.value as? SettingsUiState.Loaded ?: return
        _uiState.value = current.copy(sourceOptions = sourceOptions)
    }

    private fun saveIfValid(targetLocale: LanguageTag, cefrLevel: CefrLevel, batchSizeText: String) {
        val batchSize = batchSizeText.toIntOrNull() ?: return
        if (!batchSizeText.isValidBatchSize()) return
        viewModelScope.launch {
            userSettings.save(targetLocale, UserSettings(cefrLevel, BatchSize(batchSize)))
        }
    }

    private suspend fun reload() {
        val activeTargetLocale = obtainActiveLanguage()
        val sourceLocale = obtainSourceLanguage()
        val availableTargetLocales = obtainAvailableLanguages().filter { it != sourceLocale }
        val settings = userSettings.obtain(activeTargetLocale)
        val (reminder, canNotify) = userSettings.obtainReminder()
        _uiState.value = SettingsUiState.Loaded(
            activeTargetLocale = activeTargetLocale,
            availableTargetLocales = availableTargetLocales,
            cefrLevel = settings.cefrLevel,
            batchSizeText = settings.batchSize.value.toString(),
            isBatchSizeValid = true,
            sourceOptions = sourceFilter.obtainOptions(),
            showPackStore = sourceFilter.hasRegisteredPacks(),
            reminder = reminder,
            notificationsBlocked = reminder.enabled && !canNotify,
        )
    }
}

private fun String.isValidBatchSize(): Boolean =
    toIntOrNull()?.let { it in BatchSize.MIN..BatchSize.MAX } ?: false

/**
 * Updates only the warning. The reminder is not replaced: it only changes on this screen, and the one read back could
 * predate a save still in progress (design D7 of `add-study-reminder`).
 */
private fun MutableStateFlow<SettingsUiState>.updateNotificationsBlocked(canNotify: Boolean) {
    val current = value as? SettingsUiState.Loaded ?: return
    value = current.copy(notificationsBlocked = current.reminder.enabled && !canNotify)
}
