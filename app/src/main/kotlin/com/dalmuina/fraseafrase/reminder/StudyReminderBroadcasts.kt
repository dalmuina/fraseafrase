package com.dalmuina.fraseafrase.reminder

import android.content.Intent
import com.dalmuina.fraseafrase.core.domain.reminder.DeliverStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.ScheduleStudyReminder
import com.dalmuina.fraseafrase.core.platform.reminder.AlarmReminderScheduler
import javax.inject.Inject

/** What each broadcast of [StudyReminderReceiver] does: the alarm delivers, the system ones only schedule. */
class StudyReminderBroadcasts @Inject constructor(
    private val deliver: DeliverStudyReminder,
    private val schedule: ScheduleStudyReminder,
) {

    suspend fun handle(action: String?) {
        when (action) {
            AlarmReminderScheduler.ACTION_STUDY_REMINDER -> deliver()
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> schedule()
        }
    }
}
