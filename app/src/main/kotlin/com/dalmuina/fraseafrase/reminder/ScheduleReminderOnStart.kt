package com.dalmuina.fraseafrase.reminder

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.dalmuina.fraseafrase.core.domain.reminder.ScheduleStudyReminder
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Schedules the next reminder every time the screen comes to the foreground, e.g. after restoring a backup. */
class ScheduleReminderOnStart @Inject constructor(
    private val schedule: ScheduleStudyReminder,
) : DefaultLifecycleObserver {

    override fun onStart(owner: LifecycleOwner) {
        owner.lifecycleScope.launch { schedule() }
    }
}
