package com.dalmuina.fraseafrase.core.domain.reminder

import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject

class DeliverStudyReminder @Inject constructor(
    private val repository: StudyReminderRepository,
    private val practiceDayRepository: PracticeDayRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val obtainActiveLanguage: ObtainActiveLanguage,
    private val clock: Clock,
) {

    suspend operator fun invoke() {
        val reminder = repository.reminder()
        if (!reminder.enabled) return
        val now = clock.now()
        // Scheduled first so that no later failure breaks the chain.
        scheduler.schedule(reminder.nextAfter(now))
        if (shouldNotify(reminder, now)) notifier.notify(obtainActiveLanguage())
    }

    private suspend fun shouldNotify(reminder: StudyReminder, now: ZonedDateTime): Boolean {
        // The alarm is never early, so a local time before the chosen one means yesterday's one arrived late.
        if (now.toLocalTime() < reminder.time) return false
        // Compared by equality so that a date in the future does not silence the reminder.
        return practiceDayRepository.lastPracticeDay() != now.toLocalDate() && notifier.canNotify()
    }
}
