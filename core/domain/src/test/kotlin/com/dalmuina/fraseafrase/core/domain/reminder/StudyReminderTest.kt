package com.dalmuina.fraseafrase.core.domain.reminder

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

// Next reminder (spec: study-reminder, "Próximo recordatorio" and "El recordatorio se mantiene")
class StudyReminderTest {

    private val madrid = ZoneId.of("Europe/Madrid")

    private fun at(local: String, zone: ZoneId = madrid): ZonedDateTime = LocalDateTime.parse(local).atZone(zone)

    private fun reminderAt(time: String) = StudyReminder(enabled = true, time = LocalTime.parse(time))

    // Scenario: La hora aún no ha llegado
    @Test
    fun `given a time still to come today when computing the next one then it is today`() {
        // Given
        val now = at("2027-01-10T18:00")

        // When
        val next = reminderAt("20:00").nextAfter(now)

        // Then
        next shouldBe at("2027-01-10T20:00")
    }

    // Scenario: La hora ya ha pasado
    @Test
    fun `given a time already past today when computing the next one then it is tomorrow`() {
        // Given
        val now = at("2027-01-10T21:00")

        // When
        val next = reminderAt("20:00").nextAfter(now)

        // Then
        next shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Justo a la hora elegida
    @Test
    fun `given exactly the chosen time when computing the next one then it is tomorrow`() {
        // Given
        val now = at("2027-01-10T20:00")

        // When
        val next = reminderAt("20:00").nextAfter(now)

        // Then
        next shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Hora inexistente por el cambio de horario
    @Test
    fun `given a time skipped by daylight saving when computing the next one then it is moved forward`() {
        // Given
        val now = at("2027-03-27T12:00")

        // When
        val next = reminderAt("02:30").nextAfter(now)

        // Then
        next shouldBe at("2027-03-28T03:30")
    }

    // Scenario: Cambio de zona horaria
    @Test
    fun `given the device moved to another zone when computing the next one then it uses the new local time`() {
        // Given
        val newYork = ZoneId.of("America/New_York")
        val now = at("2027-01-10T12:00", newYork)

        // When
        val next = reminderAt("20:00").nextAfter(now)

        // Then
        next shouldBe at("2027-01-10T20:00", newYork)
    }
}
