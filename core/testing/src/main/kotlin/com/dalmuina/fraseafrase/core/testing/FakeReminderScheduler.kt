package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.reminder.ReminderScheduler
import java.time.ZonedDateTime

/** Fake of [ReminderScheduler] that exposes the only reminder currently [scheduled], or null. */
class FakeReminderScheduler(initial: ZonedDateTime? = null) : ReminderScheduler {

    var scheduled: ZonedDateTime? = initial
        private set

    override fun schedule(at: ZonedDateTime) {
        scheduled = at
    }

    override fun cancel() {
        scheduled = null
    }
}
