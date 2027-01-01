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

// Saving the reminder (spec: study-reminder, "Ajuste del recordatorio" and "Próximo recordatorio")
class SaveStudyReminderTest {

    private fun at(local: String): ZonedDateTime = LocalDateTime.parse(local).atZone(ZoneId.of("Europe/Madrid"))

    private val repository = FakeStudyReminderRepository()
    private val scheduler = FakeReminderScheduler()
    private val save = SaveStudyReminder(
        repository,
        ScheduleStudyReminder(repository, scheduler, FakeClock(at("2027-01-10T18:00"))),
    )

    // Scenario: Cambiar la hora sustituye al programado
    @Test
    fun `given a scheduled reminder when changing its time then only the new one stays scheduled`() = runTest {
        // Given
        save(StudyReminder(enabled = true, time = LocalTime.of(20, 0)))

        // When
        save(StudyReminder(enabled = true, time = LocalTime.of(19, 0)))

        // Then
        scheduler.scheduled shouldBe at("2027-01-10T19:00")
    }

    // Scenario: Desactivar cancela
    @Test
    fun `given a scheduled reminder when disabling it then nothing stays scheduled`() = runTest {
        // Given
        save(StudyReminder(enabled = true, time = LocalTime.of(20, 0)))

        // When
        save(StudyReminder(enabled = false, time = LocalTime.of(20, 0)))

        // Then
        scheduler.scheduled.shouldBeNull()
    }

    // Scenario: Desactivar conserva la hora
    @Test
    fun `given a reminder at 0730 when disabling it then the time is kept`() = runTest {
        // Given
        save(StudyReminder(enabled = true, time = LocalTime.of(7, 30)))

        // When
        save(StudyReminder(enabled = false, time = LocalTime.of(7, 30)))

        // Then
        repository.reminder() shouldBe StudyReminder(enabled = false, time = LocalTime.of(7, 30))
    }
}
