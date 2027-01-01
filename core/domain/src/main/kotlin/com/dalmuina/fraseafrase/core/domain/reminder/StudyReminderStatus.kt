package com.dalmuina.fraseafrase.core.domain.reminder

/** What the settings screen shows about the reminder. */
data class StudyReminderStatus(
    val reminder: StudyReminder,
    val canNotify: Boolean,
)
