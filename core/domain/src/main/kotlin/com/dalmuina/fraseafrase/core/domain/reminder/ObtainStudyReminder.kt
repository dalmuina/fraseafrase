package com.dalmuina.fraseafrase.core.domain.reminder

import javax.inject.Inject

class ObtainStudyReminder @Inject constructor(
    private val repository: StudyReminderRepository,
    private val notifier: ReminderNotifier,
) {

    suspend operator fun invoke(): StudyReminderStatus =
        StudyReminderStatus(repository.reminder(), notifier.canNotify())
}
