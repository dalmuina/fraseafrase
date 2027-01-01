package com.dalmuina.fraseafrase.core.platform.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderNotifier
import com.dalmuina.fraseafrase.core.platform.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class NotificationReminderNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val localizedContext: LocalizedContext,
) : ReminderNotifier {

    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    // A channel that has not been created yet counts as allowed.
    override fun canNotify(): Boolean = notificationManager.areNotificationsEnabled() &&
        notificationManager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    override fun notify(targetLocale: LanguageTag) {
        val texts = localizedContext.get()
        // Creating an existing channel only refreshes its name, which follows the interface language.
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                texts.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_study_reminder)
            .setContentTitle(texts.getString(R.string.reminder_title, nativeLanguageName(targetLocale)))
            .setContentText(texts.getString(R.string.reminder_text))
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        // Always the same id, so that a new reminder replaces the previous one.
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    // The launch intent without package matches the one of the launcher, so the existing task is resumed.
    private fun openApp(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
            launchIntent.setPackage(null)
            launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            PendingIntent.getActivity(
                context,
                REQUEST_CODE,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }

    private companion object {
        const val CHANNEL_ID = "study_reminder"
        const val NOTIFICATION_ID = 1
        const val REQUEST_CODE = 0
    }
}
