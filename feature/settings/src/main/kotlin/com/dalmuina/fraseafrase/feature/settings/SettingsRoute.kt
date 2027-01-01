package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Punto de entrada de los ajustes para `:app` (ADR-0006): conecta el [SettingsViewModel] con la pantalla sin
 * estado. Observa el estado y reenvía las acciones. Desde `remove-settings-save-button` (design D3), cada
 * edición válida se autoguarda de inmediato dentro del propio `ViewModel`: no hay ninguna señal de un solo uso
 * que consumir ni navegación a práctica que disparar desde aquí (el usuario navega pulsando la pestaña de
 * práctica, `app-navigation`). [onNavigateToSettings] reenvía la navegación al tocar el icono de idioma de la
 * propia cabecera (spec: language-indicator, "Tocar el icono estando ya en Ajustes no hace nada"); no tiene
 * efecto por defecto. Cada vez que la ruta entra en composición envía [SettingsAction.Resume] para releer las
 * fuentes vigentes (design D8 de `add-pack-composition`). [onOpenPackStore] reenvía la petición de abrir la tienda
 * de paquetes: la navegación es de `:app`, no una acción del ViewModel (design D7 de `add-pack-store`).
 * [onOpenPrivacyPolicy] reenvía la petición de abrir la política de privacidad; `:app` decide la URL y cómo abrirla
 * (design D1 de `add-privacy-policy-link`). [onOpenHowItWorks] reenvía la petición de abrir "Cómo funciona", que
 * también resuelve `:app` (design D5 de `add-welcome-tutorial`). [onOpenAppRating] reenvía la petición de valorar la
 * app; `:app` decide la URL de la ficha y cómo abrirla (design D1 de `add-rate-app-link`).
 */
@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateToSettings: () -> Unit = {},
    onOpenPackStore: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenHowItWorks: () -> Unit = {},
    onOpenAppRating: () -> Unit = {},
) {
    LaunchedEffect(Unit) { viewModel.onAction(SettingsAction.Resume) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier,
        onNavigateToSettings = onNavigateToSettings,
        onOpenPackStore = onOpenPackStore,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onOpenHowItWorks = onOpenHowItWorks,
        onOpenAppRating = onOpenAppRating,
    )
}
