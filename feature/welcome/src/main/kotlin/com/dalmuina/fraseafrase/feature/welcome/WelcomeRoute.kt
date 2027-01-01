package com.dalmuina.fraseafrase.feature.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Entry point of the welcome for `:app` (ADR-0006): connects the [WelcomeViewModel] with the stateless screen.
 * On the first page back is not intercepted, so it leaves the app without completing the welcome.
 */
@Composable
fun WelcomeRoute(modifier: Modifier = Modifier, viewModel: WelcomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.page != WelcomePage.Translate) { viewModel.onAction(WelcomeAction.Back) }
    WelcomeScreen(uiState = uiState, onAction = viewModel::onAction, modifier = modifier)
}
