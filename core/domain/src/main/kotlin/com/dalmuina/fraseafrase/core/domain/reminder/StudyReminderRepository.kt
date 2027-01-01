package com.dalmuina.fraseafrase.core.domain.reminder

/** Port of the stored reminder setting. */
interface StudyReminderRepository {

    suspend fun reminder(): StudyReminder

    suspend fun save(reminder: StudyReminder)
}
