package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dalmuina.fraseafrase.core.designsystem.component.DsSegmentedOptions
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppCornerShapes
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize

/**
 * Pantalla de ajustes sin estado (ADR-0006): pinta [uiState] y reenvía las acciones con [onAction]. La conexión
 * con el ViewModel está en [SettingsRoute]. Desde `remove-settings-save-button` (design D3) cada edición válida
 * se autoguarda de inmediato, sin confirmación visual ni botón "Guardar". La cabecera deja la `TopAppBar` de
 * Material 3 por el mismo patrón de título grande sin barra propia que usa `PracticeHeader` en
 * `PracticeSessionScreen.kt` (design D7, fix-redesign-ui-mismatches).
 */
@Composable
internal fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToSettings: () -> Unit = {},
    onOpenPackStore: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenHowItWorks: () -> Unit = {},
    onOpenAppRating: () -> Unit = {},
    is24Hour: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
) {
    when (uiState) {
        SettingsUiState.Loading -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        is SettingsUiState.Loaded -> LoadedContent(
            state = uiState,
            onAction = onAction,
            modifier = modifier,
            onNavigateToSettings = onNavigateToSettings,
            onOpenPackStore = onOpenPackStore,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenHowItWorks = onOpenHowItWorks,
            onOpenAppRating = onOpenAppRating,
            is24Hour = is24Hour,
            onOpenNotificationSettings = onOpenNotificationSettings,
        )
    }
}

@Composable
private fun LoadedContent(
    state: SettingsUiState.Loaded,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToSettings: () -> Unit = {},
    onOpenPackStore: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenHowItWorks: () -> Unit = {},
    onOpenAppRating: () -> Unit = {},
    is24Hour: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(AppTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.l),
    ) {
        SettingsHeader(
            activeLanguageCode = state.activeTargetLocale.value,
            onNavigateToSettings = onNavigateToSettings,
        )
        LanguageCard(
            state = state,
            onSelect = { code -> onAction(SettingsAction.SelectLanguage(LanguageTag(code))) },
        )
        CefrLevelCard(
            selectedLevel = state.cefrLevel,
            onSelectLevel = { onAction(SettingsAction.SelectCefrLevel(it)) },
        )
        BatchSizeCard(
            batchSizeText = state.batchSizeText,
            isValid = state.isBatchSizeValid,
            onBatchSizeTextChange = { onAction(SettingsAction.ChangeBatchSizeText(it)) },
        )
        // With only the base there is nothing to filter.
        if (state.sourceOptions.size > 1) {
            SourcesCard(
                options = state.sourceOptions,
                onToggleSource = { source, active -> onAction(SettingsAction.ToggleSource(source, active)) },
            )
        }
        StudyReminderCard(
            reminder = state.reminder,
            notificationsBlocked = state.notificationsBlocked,
            is24Hour = is24Hour,
            onToggle = { onAction(SettingsAction.ToggleReminder(it)) },
            onChangeTime = { onAction(SettingsAction.ChangeReminderTime(it)) },
            onOpenNotificationSettings = onOpenNotificationSettings,
        )
        NavigationRows(
            showPackStore = state.showPackStore,
            onOpenPackStore = onOpenPackStore,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenHowItWorks = onOpenHowItWorks,
            onOpenAppRating = onOpenAppRating,
        )
    }
}

/** The rows that leave the screen, laid out by the spacing of the enclosing column. */
@Composable
private fun NavigationRows(
    showPackStore: Boolean,
    onOpenPackStore: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenHowItWorks: () -> Unit,
    onOpenAppRating: () -> Unit,
) {
    if (showPackStore) {
        NavigationRowCard(
            text = stringResource(R.string.settings_pack_store),
            testTag = "settings-pack-store",
            onClick = onOpenPackStore,
        )
    }
    NavigationRowCard(
        text = stringResource(R.string.settings_how_it_works),
        testTag = "settings-how-it-works",
        onClick = onOpenHowItWorks,
    )
    NavigationRowCard(
        text = stringResource(R.string.settings_rate_app),
        testTag = "settings-rate-app",
        onClick = onOpenAppRating,
    )
    NavigationRowCard(
        text = stringResource(R.string.settings_privacy_policy),
        testTag = "settings-privacy-policy",
        onClick = onOpenPrivacyPolicy,
    )
}

/**
 * Row that leaves the screen (pack store, how it works, rate the app, privacy policy); the whole card is the
 * clickable control. The trailing chevron marks it as a navigation row, which a plain title card did
 * not convey.
 */
@Composable
private fun NavigationRowCard(text: String, testTag: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(AppTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Tarjeta de selección del nivel CEFR, con la rejilla de botones de [DsSegmentedOptions] (mock "Ajustes"). */
@Composable
private fun CefrLevelCard(
    selectedLevel: CefrLevel,
    onSelectLevel: (CefrLevel) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_cefr_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m),
        ) {
            Text(
                text = stringResource(R.string.settings_cefr_level_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.settings_cefr_level_help),
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary,
            )
            DsSegmentedOptions(
                options = CefrLevel.entries.map { it.name },
                selected = selectedLevel.name,
                onSelect = { onSelectLevel(CefrLevel.valueOf(it)) },
            )
        }
    }
}

/** Tarjeta del tamaño de tanda N, con un stepper +/- alrededor del texto editable (mock "Ajustes"). */
@Composable
private fun BatchSizeCard(
    batchSizeText: String,
    isValid: Boolean,
    onBatchSizeTextChange: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m),
        ) {
            Text(
                text = stringResource(R.string.settings_batch_size_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.settings_batch_size_help),
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary,
            )
            val currentBatchSize = batchSizeText.toIntOrNull()
            val errorText = stringResource(R.string.settings_batch_size_error)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
            ) {
                DecreaseBatchSizeButton(
                    enabled = currentBatchSize != null && currentBatchSize > BatchSize.MIN,
                    onClick = { onBatchSizeTextChange(steppedBatchSizeText(batchSizeText, -1)) },
                )
                BatchSizeTextField(
                    value = batchSizeText,
                    isError = !isValid,
                    errorText = errorText,
                    onValueChange = onBatchSizeTextChange,
                    modifier = Modifier.weight(1f),
                )
                IncreaseBatchSizeButton(
                    enabled = currentBatchSize != null && currentBatchSize < BatchSize.MAX,
                    onClick = { onBatchSizeTextChange(steppedBatchSizeText(batchSizeText, 1)) },
                )
            }
            // The error goes below the stepper, so that no space is reserved for it while the value is valid.
            if (!isValid) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(
                        start = AppTheme.dimensions.settingsControlHeight + AppTheme.spacing.s + AppTheme.spacing.m,
                    ),
                )
            }
        }
    }
}

/** Botón de disminuir N (design D5), con el alto de control de Ajustes y deshabilitado en [BatchSize.MIN]. */
@Composable
private fun DecreaseBatchSizeButton(enabled: Boolean, onClick: () -> Unit) {
    BatchSizeStepButton(
        enabled = enabled,
        onClick = onClick,
        description = stringResource(R.string.settings_batch_size_decrease),
    ) {
        Text(text = MINUS_SIGN, style = MaterialTheme.typography.titleLarge)
    }
}

/** Botón de aumentar N (design D5), con el alto de control de Ajustes y deshabilitado en [BatchSize.MAX]. */
@Composable
private fun IncreaseBatchSizeButton(enabled: Boolean, onClick: () -> Unit) {
    BatchSizeStepButton(
        enabled = enabled,
        onClick = onClick,
        description = stringResource(R.string.settings_batch_size_increase),
    ) {
        Icon(imageVector = Icons.Default.Add, contentDescription = null)
    }
}

/**
 * Botón +/- compartido del stepper de tamaño de tanda (mock "Ajustes", design.md decisión 2,
 * adopt-reference-mock-ui): 52dp de alto ([AppTheme.dimensions.settingsControlHeight]), sin borde,
 * fondo/texto `accentSoft`/`accentStrong` cuando está habilitado y `trackSoft`/`disabled` cuando no.
 */
@Composable
private fun BatchSizeStepButton(
    enabled: Boolean,
    onClick: () -> Unit,
    description: String,
    content: @Composable () -> Unit,
) {
    FilledIconButton(
        modifier = Modifier
            .size(AppTheme.dimensions.settingsControlHeight)
            .semantics { contentDescription = description },
        onClick = onClick,
        enabled = enabled,
        shape = AppCornerShapes.Hint,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = AppColors.AccentSoft,
            contentColor = AppColors.AccentStrong,
            disabledContainerColor = AppColors.TrackSoft,
            disabledContentColor = AppColors.Disabled,
        ),
        content = content,
    )
}

/** Resultado de pulsar +/- sobre el texto en edición: solo cambia si ya es un entero; si no, lo deja intacto. */
private fun steppedBatchSizeText(batchSizeText: String, delta: Int): String =
    batchSizeText.toIntOrNull()?.let { (it + delta).toString() } ?: batchSizeText

// Signo menos tipográfico (no el guion ASCII) para el botón de decremento, como en el mock "Ajustes"; no hay
// icono de "quitar" en material-icons-core (solo en la versión extended, no disponible en esta feature).
private const val MINUS_SIGN = "−"
