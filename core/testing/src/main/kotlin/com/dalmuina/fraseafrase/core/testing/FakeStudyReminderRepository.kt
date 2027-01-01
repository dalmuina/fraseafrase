package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository

/** In-memory fake of [StudyReminderRepository]. */
class FakeStudyReminderRepository(initial: StudyReminder = StudyReminder.DEFAULT) : StudyReminderRepository {

    private var stored = initial

    override suspend fun reminder(): StudyReminder = stored

    override suspend fun save(reminder: StudyReminder) {
        stored = reminder
    }
}
