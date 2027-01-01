package com.dalmuina.fraseafrase.core.domain.reminder

import com.dalmuina.fraseafrase.core.testing.FakeClock
import com.dalmuina.fraseafrase.core.testing.FakeReminderScheduler
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

// Rescheduling (spec: study-reminder, "El recordatorio se mantiene")
class ScheduleStudyReminderTest {

    private val scheduler = FakeReminderScheduler()

    private fun at(local: String): ZonedDateTime = LocalDateTime.parse(local).atZone(ZoneId.of("Europe/Madrid"))

    private fun useCase(enabled: Boolean, now: String) = ScheduleStudyReminder(
        FakeStudyReminderRepository(StudyReminder(enabled, LocalTime.of(20, 0))),
        scheduler,
        FakeClock(at(now)),
    )

    // Scenario: Reinicio del móvil
    @Test
    fun `given an enabled reminder when the phone boots before its time then it is scheduled for today`() = runTest {
        // Given
        val schedule = useCase(enabled = true, now = "2027-01-10T09:00")

        // When
        schedule()

        // Then
        scheduler.scheduled shouldBe at("2027-01-10T20:00")
    }

    // Scenario: Móvil apagado a la hora elegida
    @Test
    fun `given the chosen time missed while off when the phone boots then it is scheduled for tomorrow`() = runTest {
        // Given
        val schedule = useCase(enabled = true, now = "2027-01-10T22:00")

        // When
        schedule()

        // Then
        scheduler.scheduled shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Desactivado no se programa
    @Test
    fun `given a disabled reminder when the phone boots then nothing stays scheduled`() = runTest {
        // Given
        scheduler.schedule(at("2027-01-10T20:00"))
        val schedule = useCase(enabled = false, now = "2027-01-10T09:00")

        // When
        schedule()

        // Then
        scheduler.scheduled.shouldBeNull()
    }
}
