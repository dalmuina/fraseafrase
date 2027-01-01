package com.dalmuina.fraseafrase.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dalmuina.fraseafrase.core.data.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import javax.inject.Inject

/**
 * Receives the reminder alarm and the system broadcasts after which the alarm has to be scheduled again. Hilt injects
 * the fields before [onReceive] runs.
 */
@AndroidEntryPoint
class StudyReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var broadcasts: StudyReminderBroadcasts

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        launchBroadcast(
            scope = scope,
            finish = pendingResult::finish,
            logFailure = { Log.e(TAG, "Study reminder broadcast failed", it) },
        ) {
            broadcasts.handle(intent.action)
        }
    }

    private companion object {
        const val TAG = "StudyReminder"
    }
}
