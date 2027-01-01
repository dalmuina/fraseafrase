package com.dalmuina.fraseafrase.reminder

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.reminder.DeliverStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.ScheduleStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeClock
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakePracticeDayRepository
import com.dalmuina.fraseafrase.core.testing.FakeReminderNotifier
import com.dalmuina.fraseafrase.core.testing.FakeReminderScheduler
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val OWN_ACTION = "com.dalmuina.fraseafrase.action.STUDY_REMINDER"

class StudyReminderBroadcastsTest {

    private val esEs = LanguageTag("es-ES")
    private val deDe = LanguageTag("de-DE")

    private val notifier = FakeReminderNotifier()

    private fun at(local: String, zone: String = "Europe/Madrid"): ZonedDateTime =
        LocalDateTime.parse(local).atZone(ZoneId.of(zone))

    private fun broadcasts(now: ZonedDateTime, scheduler: FakeReminderScheduler): StudyReminderBroadcasts {
        val loaded = CatalogLoadResult.Loaded(emptyList())
        val catalog = FakeCatalogRepository.withCatalogs(listOf(esEs, deDe).associateWith { loaded })
        val obtainSource = ObtainSourceLanguage(FakeDeviceLocaleProvider(esEs), catalog, DefaultSourceLocale(esEs))
        val repository = FakeStudyReminderRepository(StudyReminder(enabled = true, time = LocalTime.of(20, 0)))
        val clock = FakeClock(now)
        return StudyReminderBroadcasts(
            DeliverStudyReminder(
                repository,
                FakePracticeDayRepository(),
                scheduler,
                notifier,
                ObtainActiveLanguage(FakeSettingsRepository(defaultActiveTargetLocale = deDe), obtainSource, catalog),
                clock,
            ),
            ScheduleStudyReminder(repository, scheduler, clock),
        )
    }

    // Design D6: the action of the alarm delivers the reminder
    @Test
    fun `given the alarm action when handling it then the reminder is delivered`() = runTest {
        // Given
        val scheduler = FakeReminderScheduler()
        val broadcasts = broadcasts(at("2027-01-10T20:00"), scheduler)

        // When
        broadcasts.handle(OWN_ACTION)

        // Then
        notifier.notifications.shouldContainExactly(deDe)
        scheduler.scheduled shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Reinicio del móvil (and the other system broadcasts of design D6)
    @ParameterizedTest
    @ValueSource(
        strings = [
            "android.intent.action.BOOT_COMPLETED",
            "android.intent.action.MY_PACKAGE_REPLACED",
            "android.intent.action.TIME_SET",
            "android.intent.action.TIMEZONE_CHANGED",
        ],
    )
    fun `given a system action when handling it then the next reminder is scheduled without notifying`(
        action: String,
    ) = runTest {
        // Given
        val scheduler = FakeReminderScheduler()
        val broadcasts = broadcasts(at("2027-01-10T22:00"), scheduler)

        // When
        broadcasts.handle(action)

        // Then
        notifier.notifications.shouldBeEmpty()
        scheduler.scheduled shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Reinicio del móvil
    @Test
    fun `given a phone booting before the chosen time when handling it then it is scheduled for today`() = runTest {
        // Given
        val scheduler = FakeReminderScheduler()
        val broadcasts = broadcasts(at("2027-01-10T09:00"), scheduler)

        // When
        broadcasts.handle("android.intent.action.BOOT_COMPLETED")

        // Then
        scheduler.scheduled shouldBe at("2027-01-10T20:00")
    }

    // Scenario: Cambio de zona horaria
    @Test
    fun `given a new time zone when handling the change then it is scheduled at the chosen time there`() = runTest {
        // Given
        val scheduler = FakeReminderScheduler(initial = at("2027-01-10T20:00"))
        val broadcasts = broadcasts(at("2027-01-10T12:00", "America/New_York"), scheduler)

        // When
        broadcasts.handle("android.intent.action.TIMEZONE_CHANGED")

        // Then
        scheduler.scheduled shouldBe at("2027-01-10T20:00", "America/New_York")
    }

    // Design D6: any other action does nothing
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["android.intent.action.AIRPLANE_MODE"])
    fun `given an unknown action when handling it then nothing happens`(action: String?) = runTest {
        // Given
        val scheduler = FakeReminderScheduler()
        val broadcasts = broadcasts(at("2027-01-10T20:00"), scheduler)

        // When
        broadcasts.handle(action)

        // Then
        notifier.notifications.shouldBeEmpty()
        scheduler.scheduled.shouldBeNull()
    }
}
