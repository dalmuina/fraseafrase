package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme

/**
 * Editable batch size, with the height of the +/- buttons ([AppTheme.dimensions.settingsControlHeight]).
 * `OutlinedTextField` enforces a 56dp minimum height, so the field is built on [BasicTextField] with the outlined
 * decorator and a smaller vertical content padding.
 *
 * The text is hoisted as a `String`: an internal `TextFieldState` is kept in sync with [value] in both directions.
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
    val state = rememberTextFieldState(value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        if (state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) currentOnValueChange(text)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()
    val textColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    BasicTextField(
        state = state,
        modifier = modifier
            .height(AppTheme.dimensions.settingsControlHeight)
            .semantics { if (isError) error(errorText) },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
        cursorBrush = SolidColor(if (isError) colors.errorCursorColor else colors.cursorColor),
        interactionSource = interactionSource,
        decorator = OutlinedTextFieldDefaults.decorator(
            state = state,
            enabled = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            outputTransformation = null,
            interactionSource = interactionSource,
            isError = isError,
            colors = colors,
            contentPadding = OutlinedTextFieldDefaults.contentPaddingWithoutLabel(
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
        ),
    )
}
