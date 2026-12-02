package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme

/**
 * Editable batch size, with the height of the +/- buttons ([AppTheme.dimensions.settingsControlHeight]).
 * `OutlinedTextField` enforces a 56dp minimum height, so the field is built on [BasicTextField] with the outlined
 * decoration and a smaller vertical content padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BatchSizeTextField(
    value: String,
    isError: Boolean,
    errorText: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()
    val textColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .height(AppTheme.dimensions.settingsControlHeight)
            .semantics { if (isError) error(errorText) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
        cursorBrush = SolidColor(if (isError) colors.errorCursorColor else colors.cursorColor),
        interactionSource = interactionSource,
    ) { innerTextField ->
        OutlinedTextFieldDefaults.DecorationBox(
            value = value,
            innerTextField = innerTextField,
            enabled = true,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            isError = isError,
            colors = colors,
            contentPadding = OutlinedTextFieldDefaults.contentPadding(
                top = AppTheme.spacing.xs,
                bottom = AppTheme.spacing.xs,
            ),
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = true,
                    isError = isError,
                    interactionSource = interactionSource,
                    colors = colors,
                    shape = MaterialTheme.shapes.medium,
                )
            },
        )
    }
}
