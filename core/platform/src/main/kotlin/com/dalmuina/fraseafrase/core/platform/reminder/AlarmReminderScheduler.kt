package com.dalmuina.fraseafrase.core.platform.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * [ReminderScheduler] on top of [AlarmManager], with an inexact alarm. The broadcast is addressed by
 * action and own package, so that this module does not need to know the receiver.
 */
class AlarmReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun schedule(at: ZonedDateTime) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), reminderBroadcast())
    }

    override fun cancel() {
        alarmManager.cancel(reminderBroadcast())
    }

    // A single PendingIntent, so that scheduling again replaces the previous alarm.
    private fun reminderBroadcast(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(ACTION_STUDY_REMINDER).setPackage(context.packageName),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val ACTION_STUDY_REMINDER = "com.dalmuina.fraseafrase.action.STUDY_REMINDER"
        private const val REQUEST_CODE = 0
    }
}
