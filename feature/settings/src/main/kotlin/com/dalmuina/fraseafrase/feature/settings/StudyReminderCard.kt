package com.dalmuina.fraseafrase.feature.settings

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Card of the daily study reminder: its switch, the time (only while enabled) with its picker, and the warning
 * shown when the system does not let the app notify.
 */
@Composable
internal fun StudyReminderCard(
    reminder: StudyReminder,
    notificationsBlocked: Boolean,
    is24Hour: Boolean,
    onToggle: (Boolean) -> Unit,
    onChangeTime: (LocalTime) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings-reminder-card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        // Same insets as SourcesCard: ListItem already pads its content.
        Column(modifier = Modifier.padding(horizontal = AppTheme.spacing.s, vertical = AppTheme.spacing.m)) {
            ReminderSwitchRow(enabled = reminder.enabled, onToggle = onToggle)
            if (reminder.enabled) {
                ReminderTimeRow(time = reminder.time, is24Hour = is24Hour, onClick = { pickerOpen = true })
            }
            if (notificationsBlocked) {
                BlockedNotificationsWarning(onOpenNotificationSettings)
            }
        }
    }

    if (pickerOpen) {
        ReminderTimePickerDialog(
            time = reminder.time,
            is24Hour = is24Hour,
            onAccept = {
                pickerOpen = false
                onChangeTime(it)
            },
            onDismiss = { pickerOpen = false },
        )
    }
}

@Composable
private fun ReminderSwitchRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    ListItem(
        supportingContent = { Text(text = stringResource(R.string.settings_reminder_help)) },
        trailingContent = { Switch(checked = enabled, onCheckedChange = null) },
        colors = reminderRowColors(),
        modifier = Modifier
            .testTag("settings-reminder-switch")
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onToggle),
    ) {
        Text(
            text = stringResource(R.string.settings_reminder_title),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun ReminderTimeRow(time: LocalTime, is24Hour: Boolean, onClick: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = if (is24Hour) "HH:mm" else DateFormat.getBestDateTimePattern(locale, "hm")
    ListItem(
        trailingContent = {
            Text(
                text = DateTimeFormatter.ofPattern(pattern, locale).format(time),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        },
        colors = reminderRowColors(),
        modifier = Modifier
            .testTag("settings-reminder-time")
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text = stringResource(R.string.settings_reminder_time))
    }
}

@Composable
private fun reminderRowColors() = ListItemDefaults.colors(
    containerColor = MaterialTheme.colorScheme.surface,
    supportingColor = AppColors.TextSecondary,
)

@Composable
private fun BlockedNotificationsWarning(onOpenNotificationSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = AppTheme.spacing.m)
            .testTag("settings-reminder-blocked"),
    ) {
        Text(
            text = stringResource(R.string.settings_reminder_blocked),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        TextButton(
            onClick = onOpenNotificationSettings,
            modifier = Modifier.testTag("settings-reminder-open-system"),
        ) {
            Text(text = stringResource(R.string.settings_reminder_open_system))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    time: LocalTime,
    is24Hour: Boolean,
    onAccept: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = is24Hour)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.settings_reminder_time)) },
        confirmButton = {
            TextButton(onClick = { onAccept(LocalTime.of(state.hour, state.minute)) }) {
                Text(text = stringResource(R.string.settings_reminder_accept))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.settings_reminder_cancel))
            }
        },
    ) {
        TimePicker(state = state)
    }
}
