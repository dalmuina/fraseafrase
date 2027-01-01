package com.dalmuina.fraseafrase.core.domain.reminder

import java.time.LocalTime
import java.time.ZonedDateTime

/** Optional daily study reminder, shared by every target language (spec `study-reminder`). */
data class StudyReminder(
    val enabled: Boolean,
    val time: LocalTime,
) {

    /** The next moment, strictly after [now], at which the local clock of [now]'s zone shows [time]. */
    fun nextAfter(now: ZonedDateTime): ZonedDateTime {
        val today = ZonedDateTime.of(now.toLocalDate(), time, now.zone)
        return if (today.isAfter(now)) today else ZonedDateTime.of(now.toLocalDate().plusDays(1), time, now.zone)
    }

    companion object {
        val DEFAULT = StudyReminder(enabled = false, time = LocalTime.of(20, 0))
    }
}
