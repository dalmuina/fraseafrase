package com.dalmuina.fraseafrase.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log

private const val TAG = "NotificationSettings"

/** Asks the device to open the notification settings of the app; does nothing if it has no such screen. */
internal fun Context.openNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    try {
        startActivity(intent)
    } catch (exception: ActivityNotFoundException) {
        Log.w(TAG, "No activity handles the notification settings", exception)
    }
}
