package com.dalmuina.fraseafrase.feature.progress

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalmuina.fraseafrase.core.designsystem.component.DsHeroStat
import com.dalmuina.fraseafrase.core.designsystem.component.DsLanguageBadge
import com.dalmuina.fraseafrase.core.designsystem.component.DsLevelBadge
import com.dalmuina.fraseafrase.core.designsystem.component.DsProgressBar
import com.dalmuina.fraseafrase.core.designsystem.component.levelBadgeAccentColor
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.designsystem.R as DsR

/**
 * Pantalla de progreso sin estado (ADR-0006): pinta [uiState], sin acciones de usuario todavía (ver
 * [ProgressAction]). La conexión con el ViewModel está en [ProgressRoute]. La cabecera deja la
 * `TopAppBar` de Material 3 por el mismo patrón de título grande sin barra propia que usa
 * `PracticeHeader` en `PracticeSessionScreen.kt` (design D7, fix-redesign-ui-mismatches).
 */
@Composable
internal fun ProgressScreen(
    uiState: ProgressUiState,
    modifier: Modifier = Modifier,
    onNavigateToSettings: () -> Unit = {},
) {
    when (uiState) {
        ProgressUiState.Loading -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        is ProgressUiState.Content -> ContentState(
            state = uiState,
            modifier = modifier,
            onNavigateToSettings = onNavigateToSettings,
        )
        ProgressUiState.CatalogError -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.progress_catalog_error))
        }
    }
}

@Composable
private fun ContentState(
    state: ProgressUiState.Content,
    modifier: Modifier = Modifier,
    onNavigateToSettings: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.l),
    ) {
        ProgressHeader(languageCode = state.activeTargetLocale.value, onNavigateToSettings = onNavigateToSettings)
        DsHeroStat(
            value = state.totalAvailable.toString(),
            label = stringResource(R.string.progress_available_label),
            secondaryLine = stringResource(R.string.progress_cefr_level_format, state.cefrLevel.name),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress_available_tile"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            decoration = { HeroDecoration() },
        )

        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m)) {
            for (value in 0..Level.MAX_LEVEL) {
                LevelRow(
                    level = value,
                    count = state.byLevel[Level(value)] ?: 0,
                    totalAvailable = state.totalAvailable,
                )
            }
        }
    }
}

/**
 * Fila de un nivel de consolidación: la insignia (que ya nombra el rango, también "Sin rango" en el
 * nivel 0) y la cifra en una línea, y debajo la barra a todo el ancho. Así todas las barras miden lo
 * mismo, sea cual sea la longitud de la etiqueta de la insignia en cada idioma.
 */
@Composable
private fun LevelRow(level: Int, count: Int, totalAvailable: Int) {
    val proportion = if (totalAvailable > 0) count / totalAvailable.toFloat() else 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_level_row_$level"),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DsLevelBadge(level)
            Text(
                text = pluralStringResource(R.plurals.progress_phrases_count_format, count, count),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = RankRowCountFontSize,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
        DsProgressBar(
            progress = proportion,
            color = levelBadgeAccentColor(level) ?: MaterialTheme.colorScheme.primary,
            trackColor = AppColors.TrackSoft,
            modifier = Modifier
                .fillMaxWidth()
                .height(AppTheme.dimensions.rankBarHeight)
                .testTag("progress_level_bar_$level"),
        )
    }
}

/**
 * Título "Progreso" junto al icono circular del idioma destino activo (spec: language-indicator, "Icono del
 * idioma activo en la cabecera"); tocarlo navega a Ajustes (spec: language-indicator, "Tocar el icono navega
 * a Ajustes"), igual que `PracticeHeader` en `PracticeSessionScreen.kt` (`:feature:session`).
 */
@Composable
private fun ProgressHeader(languageCode: String, onNavigateToSettings: () -> Unit) {
    // The content column already pads by `spacing.m`; the extra `spacing.s` puts the title at `spacing.l`
    // from the top and sides, the same margins as `PracticeHeader` (design/mock/design-tokens.md "Cabecera").
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = AppTheme.spacing.s, end = AppTheme.spacing.s, top = AppTheme.spacing.s),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.progress_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        DsLanguageBadge(
            languageCode = languageCode,
            modifier = Modifier
                .clickable(onClick = onNavigateToSettings)
                .testTag("progress_language_badge"),
        )
    }
}

// Cifra de cada fila de rango (design/mock/screens/04-progreso.html): 18sp/700, un tamaño y peso
// propios de esta fila sin rol equivalente en MaterialTheme.typography, aplicados con `.copy()`
// sobre titleMedium (familia Inter) como ya documenta Type.kt para variaciones locales de un
// mismo slot (adopt-reference-mock-ui, tasks 8.2).
private val RankRowCountFontSize = 18.sp

/**
 * Decoración de la tarjeta destacada de Progreso: el loro feliz del icono (`ic_loro_feliz`) a la derecha,
 * centrado en vertical y con las esquinas redondeadas (new-logo, vía rápida; sustituye a los hexágonos
 * decorativos de adopt-reference-mock-ui, tasks 8.1). `Modifier.matchParentSize()` evita que la
 * decoración agrande la tarjeta; [DsHeroStat] recorta lo que sobresalga con su forma.
 */
@Composable
private fun BoxScope.HeroDecoration() {
    val parrotSize = 104.dp
    val parrotCornerRadius = 26.dp
    val parrotInsetEnd = 18.dp
    Box(modifier = Modifier.matchParentSize()) {
        Image(
            painter = painterResource(DsR.drawable.ic_loro_feliz),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = parrotInsetEnd)
                .size(parrotSize)
                .clip(RoundedCornerShape(parrotCornerRadius))
                .testTag("progress_hero_parrot"),
        )
    }
}
