package com.dalmuina.fraseafrase.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmuina.fraseafrase.feature.welcome.WelcomeRoute

/**
 * Content of the activity (design D5): the welcome until it is completed, then [FraseAFraseApp], so neither Practice
 * nor the bottom bar exist during the welcome. While the saved state is read only the theme background is shown.
 */
@Composable
fun FraseAFraseRoot(modifier: Modifier = Modifier, viewModel: StartViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (uiState) {
        StartUiState.Loading -> Surface(modifier = modifier.fillMaxSize()) {}
        // The Scaffold keeps the welcome clear of the system bars and paints the theme background.
        StartUiState.Welcome -> Scaffold(modifier = modifier) { innerPadding ->
            WelcomeRoute(modifier = Modifier.padding(innerPadding))
        }
        StartUiState.Main -> FraseAFraseApp(modifier)
    }
}
