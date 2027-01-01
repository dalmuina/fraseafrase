package com.dalmuina.fraseafrase.core.domain.reminder

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.DefaultSourceLocale
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.ObtainSourceLanguage
import com.dalmuina.fraseafrase.core.domain.settings.ObtainActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeClock
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakePracticeDayRepository
import com.dalmuina.fraseafrase.core.testing.FakeReminderNotifier
import com.dalmuina.fraseafrase.core.testing.FakeReminderScheduler
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

// Delivery (spec: study-reminder, "Recordar solo si no se ha practicado")
class DeliverStudyReminderTest {

    private val esEs = LanguageTag("es-ES")
    private val deDe = LanguageTag("de-DE")

    private val scheduler = FakeReminderScheduler()
    private val notifier = FakeReminderNotifier()

    private fun at(local: String): ZonedDateTime = LocalDateTime.parse(local).atZone(ZoneId.of("Europe/Madrid"))

    private fun useCase(
        now: String,
        reminder: StudyReminder = StudyReminder(enabled = true, time = LocalTime.of(20, 0)),
        lastPracticeDay: String? = "2027-01-09",
        settings: SettingsRepository = FakeSettingsRepository(defaultActiveTargetLocale = deDe),
    ): DeliverStudyReminder {
        val loaded = CatalogLoadResult.Loaded(emptyList())
        val catalog = FakeCatalogRepository.withCatalogs(listOf(esEs, deDe).associateWith { loaded })
        val obtainSource = ObtainSourceLanguage(FakeDeviceLocaleProvider(esEs), catalog, DefaultSourceLocale(esEs))
        return DeliverStudyReminder(
            FakeStudyReminderRepository(reminder),
            FakePracticeDayRepository(lastPracticeDay?.let(LocalDate::parse)),
            scheduler,
            notifier,
            ObtainActiveLanguage(settings, obtainSource, catalog),
            FakeClock(at(now)),
        )
    }

    // Scenario: Sin práctica ese día
    @Test
    fun `given no practice today when the reminder arrives then it notifies and schedules the next one`() = runTest {
        // Given
        val deliver = useCase(now = "2027-01-10T20:10")

        // When
        deliver()

        // Then
        notifier.notifications.shouldContainExactly(deDe)
        scheduler.scheduled shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Nunca se ha practicado
    @Test
    fun `given no practice ever when the reminder arrives then it notifies`() = runTest {
        // Given
        val deliver = useCase(now = "2027-01-10T20:00", lastPracticeDay = null)

        // When
        deliver()

        // Then
        notifier.notifications.shouldContainExactly(deDe)
    }

    // Scenario: Ya se ha practicado en otro idioma
    @Test
    fun `given practice today in another language when the reminder arrives then it does not notify`() = runTest {
        // Given: the practice day is shared by every target language and the active one is de-DE
        val deliver = useCase(now = "2027-01-10T20:00", lastPracticeDay = "2027-01-10")

        // When
        deliver()

        // Then
        notifier.notifications.shouldBeEmpty()
        scheduler.scheduled shouldBe at("2027-01-11T20:00")
    }

    // Scenario: Fecha de práctica futura
    @Test
    fun `given a practice day in the future when the reminder arrives then it notifies`() = runTest {
        // Given
        val deliver = useCase(now = "2027-01-10T20:00", lastPracticeDay = "2027-02-01")

        // When
        deliver()

        // Then
        notifier.notifications.shouldContainExactly(deDe)
    }

    // Scenario: Retraso hasta el día siguiente
    @Test
    fun `given a reminder delayed past midnight when it arrives then it does not notify`() = runTest {
        // Given
        val deliver = useCase(
            now = "2027-01-11T00:20",
            reminder = StudyReminder(enabled = true, time = LocalTime.of(23, 50)),
        )

        // When
        deliver()

        // Then
        notifier.notifications.shouldBeEmpty()
        scheduler.scheduled shouldBe at("2027-01-11T23:50")
    }

    // Scenario: Desactivado antes de llegar
    @Test
    fun `given a disabled reminder when a stale one arrives then it neither notifies nor schedules`() = runTest {
        // Given
        val deliver = useCase(now = "2027-01-10T20:00", reminder = StudyReminder.DEFAULT)

        // When
        deliver()

        // Then
        notifier.notifications.shouldBeEmpty()
        scheduler.scheduled.shouldBeNull()
    }

    // Scenario: Notificaciones bloqueadas
    @Test
    fun `given blocked notifications when the reminder arrives then it only schedules the next one`() = runTest {
        // Given
        notifier.allowed = false
        val deliver = useCase(now = "2027-01-10T20:00")

        // When
        deliver()

        // Then
        notifier.notifications.shouldBeEmpty()
        scheduler.scheduled shouldBe at("2027-01-11T20:00")
    }

    // Requirement: the next one is always scheduled, even if a later step fails
    @Test
    fun `given an unreadable active language when the reminder arrives then the next one is already scheduled`() =
        runTest {
            // Given
            val failing = object : SettingsRepository by FakeSettingsRepository() {
                override suspend fun activeTargetLocale(): LanguageTag = throw IOException("unreadable")
            }
            val deliver = useCase(now = "2027-01-10T20:00", settings = failing)

            // When
            shouldThrow<IOException> { deliver() }

            // Then
            scheduler.scheduled shouldBe at("2027-01-11T20:00")
        }
}
