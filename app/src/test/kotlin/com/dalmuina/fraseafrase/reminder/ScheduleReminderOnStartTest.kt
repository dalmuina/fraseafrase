package com.dalmuina.fraseafrase.reminder

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
import com.dalmuina.fraseafrase.core.domain.reminder.ScheduleStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.testing.FakeClock
import com.dalmuina.fraseafrase.core.testing.FakeReminderScheduler
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleReminderOnStartTest {

    // lifecycleScope runs on Dispatchers.Main.
    @JvmField
    @RegisterExtension
    val mainDispatcherExtension = MainDispatcherExtension()

    private val scheduler = FakeReminderScheduler()

    private fun at(local: String): ZonedDateTime = LocalDateTime.parse(local).atZone(ZoneId.of("Europe/Madrid"))

    // Scenario: La app pasa a primer plano
    @Test
    fun `given an enabled reminder with none scheduled when coming to the foreground then it is scheduled`() {
        // Given
        val repository = FakeStudyReminderRepository(StudyReminder(enabled = true, time = LocalTime.of(20, 0)))
        val schedule = ScheduleStudyReminder(repository, scheduler, FakeClock(at("2027-01-10T09:00")))
        val owner = TestLifecycleOwner(Lifecycle.State.CREATED, mainDispatcherExtension.testDispatcher)
        owner.lifecycle.addObserver(ScheduleReminderOnStart(schedule))

        // When
        owner.handleLifecycleEvent(Lifecycle.Event.ON_START)

        // Then
        scheduler.scheduled shouldBe at("2027-01-10T20:00")
    }
}
