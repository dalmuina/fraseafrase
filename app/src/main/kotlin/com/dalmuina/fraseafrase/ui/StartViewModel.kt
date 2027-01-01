package com.dalmuina.fraseafrase.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dalmuina.fraseafrase.core.domain.welcome.ObserveWelcomeCompleted
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** What the app shows on start. */
sealed interface StartUiState {
    data object Loading : StartUiState

    data object Welcome : StartUiState

    data object Main : StartUiState
}

/** Decides between the welcome and the main screens, following the saved welcome state (design D5). */
@HiltViewModel
class StartViewModel @Inject constructor(observeWelcomeCompleted: ObserveWelcomeCompleted) : ViewModel() {

    val uiState: StateFlow<StartUiState> = observeWelcomeCompleted()
        .map { completed -> if (completed) StartUiState.Main else StartUiState.Welcome }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), StartUiState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
