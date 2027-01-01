package com.dalmuina.fraseafrase.core.domain.reminder

import java.time.LocalDate

/** Port of the local date of the last practice, in any target language. */
interface PracticeDayRepository {

    suspend fun lastPracticeDay(): LocalDate?

    /** Best effort: a storage failure is absorbed, since losing the date only causes one extra reminder. */
    suspend fun record(day: LocalDate)
}
