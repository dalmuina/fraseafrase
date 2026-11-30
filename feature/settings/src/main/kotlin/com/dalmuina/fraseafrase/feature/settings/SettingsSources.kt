package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterOption

/**
 * Tarjeta del filtro de fuentes de frases, con una fila por opción. Toda la fila es el control conmutable, para
 * que su nombre y su estado se anuncien juntos; el interruptor de la única fuente activa está deshabilitado.
 */
@Composable
internal fun SourcesCard(
    options: List<SourceFilterOption>,
    onToggleSource: (PhraseSource, Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(vertical = AppTheme.spacing.m)) {
            Text(
                text = stringResource(R.string.settings_sources_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.m),
            )
            options.forEach { option -> SourceRow(option = option, onToggleSource = onToggleSource) }
        }
    }
}

@Composable
private fun SourceRow(
    option: SourceFilterOption,
    onToggleSource: (PhraseSource, Boolean) -> Unit,
) {
    val enabled = option.canDeactivate || !option.isActive
    val testTagSuffix = when (val source = option.source) {
        PhraseSource.Base -> "base"
        is PhraseSource.Pack -> source.id.value
    }
    ListItem(
        headlineContent = { Text(text = option.packName ?: stringResource(R.string.settings_sources_base)) },
        trailingContent = { Switch(checked = option.isActive, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier
            .testTag("source_switch_$testTagSuffix")
            .toggleable(
                value = option.isActive,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { onToggleSource(option.source, it) },
            ),
    )
}
