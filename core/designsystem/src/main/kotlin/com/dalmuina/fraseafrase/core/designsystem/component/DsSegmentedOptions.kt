package com.dalmuina.fraseafrase.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppCornerShapes
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme

/**
 * Fila de botones de selección única, con el mismo ancho cada uno (rejilla de nivel del mock
 * "Ajustes"). Marca [selected] y notifica la opción pulsada por [onSelect].
 */
@Composable
fun DsSegmentedOptions(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s)
    ) {
        options.forEach { option ->
            SegmentedOption(
                text = option,
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** 52dp de alto y borde de 2dp: `primary` si está seleccionado; si no, `track`/`textOnLevel`. */
@Composable
private fun SegmentedOption(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else AppColors.Track
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else AppColors.TextOnLevel
    Box(
        modifier = modifier
            .height(AppTheme.dimensions.settingsControlHeight)
            .clip(AppCornerShapes.Hint)
            .background(containerColor)
            .border(BorderStroke(SEGMENT_BORDER_WIDTH, borderColor), AppCornerShapes.Hint)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}

private val SEGMENT_BORDER_WIDTH = 2.dp

@PreviewLightDark
@Composable
private fun DsSegmentedOptionsPreview() {
    AppTheme {
        Surface {
            DsSegmentedOptions(
                options = listOf("A1", "A2", "B1", "B2", "C1", "C2"),
                selected = "A2",
                onSelect = {}
            )
        }
    }
}
