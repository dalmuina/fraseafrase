package com.dalmuina.fraseafrase.core.domain.time

import java.time.ZonedDateTime

/** Current date and time in the device zone, read on every call because the zone can change. */
interface Clock {

    fun now(): ZonedDateTime
}
