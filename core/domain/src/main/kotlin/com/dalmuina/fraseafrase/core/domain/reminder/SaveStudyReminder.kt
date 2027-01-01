package com.dalmuina.fraseafrase.core.domain.reminder

import javax.inject.Inject

class SaveStudyReminder @Inject constructor(
    private val repository: StudyReminderRepository,
    private val scheduleStudyReminder: ScheduleStudyReminder,
) {

    suspend operator fun invoke(reminder: StudyReminder) {
        repository.save(reminder)
        scheduleStudyReminder()
    }
}
