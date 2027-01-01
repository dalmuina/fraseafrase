package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.reminder.PracticeDayRepository
import java.time.LocalDate

/** In-memory fake of [PracticeDayRepository]. */
class FakePracticeDayRepository(initial: LocalDate? = null) : PracticeDayRepository {

    private var stored = initial

    override suspend fun lastPracticeDay(): LocalDate? = stored

    override suspend fun record(day: LocalDate) {
        stored = day
    }
}
