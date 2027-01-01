package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.time.Clock
import java.time.ZonedDateTime

/** Fake of [Clock] that returns [current] until a test changes it. */
class FakeClock(var current: ZonedDateTime) : Clock {

    override fun now(): ZonedDateTime = current
}
