package com.dalmuina.fraseafrase.core.platform.time

import com.dalmuina.fraseafrase.core.domain.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject

class SystemClock @Inject constructor() : Clock {

    override fun now(): ZonedDateTime = ZonedDateTime.now()
}
