package com.dalmuina.fraseafrase.core.domain.reminder

import java.time.ZonedDateTime

/** Port that keeps at most one reminder scheduled. */
interface ReminderScheduler {

    /** Schedules the reminder at [at], replacing the one previously scheduled. */
    fun schedule(at: ZonedDateTime)

    fun cancel()
}
