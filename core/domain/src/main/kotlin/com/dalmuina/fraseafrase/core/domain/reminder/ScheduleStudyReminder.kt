package com.dalmuina.fraseafrase.core.domain.reminder

import com.dalmuina.fraseafrase.core.domain.time.Clock
import javax.inject.Inject

class ScheduleStudyReminder @Inject constructor(
    private val repository: StudyReminderRepository,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
) {

    suspend operator fun invoke() {
        val reminder = repository.reminder()
        if (reminder.enabled) scheduler.schedule(reminder.nextAfter(clock.now())) else scheduler.cancel()
    }
}
