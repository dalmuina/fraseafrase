package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository
import com.dalmuina.fraseafrase.core.testing.FakeReminderNotifier
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository

/** Fakes of the study reminder ports. */
internal data class ReminderFakes(
    val repository: StudyReminderRepository = FakeStudyReminderRepository(),
    val notifier: FakeReminderNotifier = FakeReminderNotifier(),
)
