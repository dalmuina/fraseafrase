package com.dalmuina.fraseafrase.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.dalmuina.fraseafrase.R
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppCornerShapes
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.feature.progress.ProgressRoute
import com.dalmuina.fraseafrase.feature.session.PracticeSessionRoute
import com.dalmuina.fraseafrase.feature.settings.SettingsRoute
import com.dalmuina.fraseafrase.feature.store.StoreRoute
import com.dalmuina.fraseafrase.feature.welcome.HowItWorksRoute
import com.dalmuina.fraseafrase.ui.navigation.BottomDestination
import com.dalmuina.fraseafrase.ui.navigation.SettingsDestination
import com.dalmuina.fraseafrase.core.designsystem.R as DesignSystemR

/**
 * Barra de navegación inferior de tres destinos de igual nivel (design.md - Decisions, "Barra de
 * navegación inferior en `:app`"): práctica, progreso y ajustes. Cambiar de pestaña selecciona qué
 * `Route` se compone, sin pila de navegación (ADR-0010: solo `:app` conoce las features). La tienda de
 * paquetes (add-pack-store design D8) y "Cómo funciona" (add-welcome-tutorial design D5) se apilan sobre Ajustes
 * sin cambiar la barra inferior. La pestaña y lo abierto en Ajustes se guardan con `rememberSaveable` y sobreviven
 * a la recreación de la actividad (fix-navigation-saveable, design D1); la tienda restaurada empieza de cero por
 * dentro (design D3).
 */
@Composable
fun FraseAFraseApp(modifier: Modifier = Modifier) {
    var selectedDestination by rememberSaveable { mutableStateOf(BottomDestination.Practice) }
    var settingsDestination by rememberSaveable { mutableStateOf(SettingsDestination.Settings) }
    val selectDestination: (BottomDestination) -> Unit = {
        settingsDestination = SettingsDestination.Settings
        selectedDestination = it
    }
    // La barra flotante ya no es el `bottomBar` del `Scaffold` (design D2, bottom-bar-navigation):
    // vive como overlay hermano del contenido, igual que `RevertLastAnswerButton` en
    // `:feature:session`, para poder controlar ella misma su `windowInsetsPadding` sin el recorte de
    // altura fija que causaba el defecto original.
    // Hueco reservado para la barra flotante: su alto de contenido más el margen flotante a ambos
    // lados (arriba y abajo de la `Row`, design D1/D4). Se suma a los insets por defecto del
    // `Scaffold` (en vez de pasarse como `bottomBar`, que ya no existe) para que el contenido de cada
    // pantalla quede igualmente por encima de la barra flotante.
    val bottomBarReservedHeight = AppTheme.dimensions.navHeight + AppTheme.dimensions.navFloatingMargin * 2
    Box(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets
                .add(WindowInsets(bottom = bottomBarReservedHeight)),
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (selectedDestination) {
                BottomDestination.Practice -> PracticeSessionRoute(
                    modifier = contentModifier,
                    onNavigateToProgress = { selectedDestination = BottomDestination.Progress },
                    onNavigateToSettings = { selectedDestination = BottomDestination.Settings },
                )
                BottomDestination.Progress -> ProgressRoute(
                    modifier = contentModifier,
                    onNavigateToSettings = { selectedDestination = BottomDestination.Settings },
                )
                BottomDestination.Settings -> SettingsTab(
                    destination = settingsDestination,
                    onDestinationChange = { settingsDestination = it },
                    modifier = contentModifier,
                )
            }
        }
        FraseAFraseBottomBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedDestination = selectedDestination,
            onDestinationSelected = selectDestination,
        )
    }
}

/** The Settings tab: the screen and what opens over it. "How it works" handles back by itself. */
@Composable
private fun SettingsTab(
    destination: SettingsDestination,
    onDestinationChange: (SettingsDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val close = { onDestinationChange(SettingsDestination.Settings) }
    BackHandler(enabled = destination == SettingsDestination.Store, onBack = close)
    when (destination) {
        SettingsDestination.Settings -> SettingsRoute(
            modifier = modifier,
            onOpenPackStore = { onDestinationChange(SettingsDestination.Store) },
            onOpenAppRating = uriHandler::openAppRating,
            onOpenPrivacyPolicy = uriHandler::openPrivacyPolicy,
            onOpenHowItWorks = { onDestinationChange(SettingsDestination.HowItWorks) },
            onOpenNotificationSettings = context::openNotificationSettings,
        )
        SettingsDestination.Store -> StoreWithOwnViewModel(onBack = close, modifier = modifier)
        SettingsDestination.HowItWorks -> HowItWorksRoute(onClose = close, modifier = modifier)
    }
}

/**
 * Without a navigation stack the store ViewModel would belong to the activity and outlive the screen, so each
 * opening gets its own [ViewModelStore], cleared on leaving (add-pack-store design D8). The Hilt factory and its
 * creation extras still come from the activity.
 */
@Composable
private fun StoreWithOwnViewModel(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activityOwner = checkNotNull(LocalViewModelStoreOwner.current) as HasDefaultViewModelProviderFactory
    val storeOwner = remember(activityOwner) {
        object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory by activityOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(storeOwner) {
        onDispose { storeOwner.viewModelStore.clear() }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides storeOwner) {
        StoreRoute(onBack = onBack, modifier = modifier)
    }
}

/**
 * Barra de navegación inferior propiamente dicha, extraída de [FraseAFraseApp] para mantener su
 * longitud dentro del límite de detekt. Cada destino muestra uno de los `ic_nav_*` del mock además
 * de su etiqueta de texto (spec `app-navigation`, design D5; adopt-reference-mock-ui design D7).
 *
 * Superficie flotante en cápsula, no `NavigationBar` a sangre (bottom-bar-navigation, design D1):
 * aplica ella misma el inset de la barra de navegación del sistema y, encima, el margen flotante
 * (design D1/D4), en vez de depender de los insets internos de `NavigationBar` combinados con una
 * altura externa fija -- eso era precisamente lo que recortaba el contenido de los tres destinos
 * contra la barra del sistema.
 */
@Composable
private fun FraseAFraseBottomBar(
    selectedDestination: BottomDestination,
    onDestinationSelected: (BottomDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    // El margen flotante se aplica en un `Box` envolvente, no directamente en el `Surface`: los
    // destinos de `NavigationBarItem` reparten el ancho con `Modifier.weight` (interno de Material 3),
    // así que un `Surface` con margen y contenido ponderado en la misma cadena de modificadores acaba
    // ocupando igualmente el ancho completo disponible (el margen se "cancela" matemáticamente); al
    // reservar el margen en el `Box` exterior, el `Surface` interior sí queda con el ancho reducido.
    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(AppTheme.dimensions.navFloatingMargin),
    ) {
        Surface(
            modifier = Modifier.testTag("bottom-nav-bar"),
            shape = AppCornerShapes.FloatingNav,
            shadowElevation = AppTheme.dimensions.navFloatingElevation,
        ) {
            Row(modifier = Modifier.height(AppTheme.dimensions.navHeight)) {
                FraseAFraseBottomBarItem(
                    tag = "nav-practice",
                    selected = selectedDestination == BottomDestination.Practice,
                    onClick = { onDestinationSelected(BottomDestination.Practice) },
                    iconRes = DesignSystemR.drawable.ic_nav_practicar,
                    label = stringResource(R.string.nav_practice),
                )
                FraseAFraseBottomBarItem(
                    tag = "nav-progress",
                    selected = selectedDestination == BottomDestination.Progress,
                    onClick = { onDestinationSelected(BottomDestination.Progress) },
                    iconRes = DesignSystemR.drawable.ic_nav_progreso,
                    label = stringResource(R.string.nav_progress),
                )
                FraseAFraseBottomBarItem(
                    tag = "nav-settings",
                    selected = selectedDestination == BottomDestination.Settings,
                    onClick = { onDestinationSelected(BottomDestination.Settings) },
                    iconRes = DesignSystemR.drawable.ic_nav_ajustes,
                    label = stringResource(R.string.nav_settings),
                )
            }
        }
    }
}

/**
 * Un destino de la barra de navegación inferior. El indicador de píldora detrás del icono
 * seleccionado (64x32dp `accentSoft`) se dibuja a mano porque Material 3 fija internamente su
 * ancho a `NavigationBarVerticalItemTokens.ActiveIndicatorWidth` (56dp, sin parámetro público para
 * cambiarlo): el indicador por defecto se desactiva con `indicatorColor = Color.Transparent`
 * (adopt-reference-mock-ui, design D7).
 */
@Composable
private fun RowScope.FraseAFraseBottomBarItem(
    tag: String,
    selected: Boolean,
    onClick: () -> Unit,
    iconRes: Int,
    label: String,
) {
    NavigationBarItem(
        modifier = Modifier.testTag(tag),
        selected = selected,
        onClick = onClick,
        icon = {
            Box(contentAlignment = Alignment.Center) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .testTag("$tag-indicator")
                            .size(
                                width = AppTheme.dimensions.navIndicatorWidth,
                                height = AppTheme.dimensions.navIndicatorHeight,
                            )
                            .background(color = AppColors.AccentSoft, shape = AppCornerShapes.FloatingNav),
                    )
                }
                Icon(
                    modifier = Modifier
                        .testTag("$tag-icon")
                        .size(AppTheme.dimensions.navIconSize),
                    imageVector = ImageVector.vectorResource(id = iconRes),
                    tint = if (selected) MaterialTheme.colorScheme.primary else AppColors.TextSecondary,
                    contentDescription = null,
                )
            }
        },
        label = {
            Text(
                modifier = Modifier.testTag("$tag-label"),
                text = label,
                color = if (selected) MaterialTheme.colorScheme.onSurface else AppColors.TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
    )
}
