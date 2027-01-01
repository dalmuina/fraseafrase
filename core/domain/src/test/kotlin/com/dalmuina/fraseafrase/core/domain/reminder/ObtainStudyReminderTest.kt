package com.dalmuina.fraseafrase.core.domain.reminder

import com.dalmuina.fraseafrase.core.testing.FakeReminderNotifier
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalTime

// What settings shows (spec: settings-screen, "Aviso de notificaciones bloqueadas")
class ObtainStudyReminderTest {

    // Scenario: Notificaciones bloqueadas
    @Test
    fun `given an enabled reminder and blocked notifications when obtaining then both are reported`() = runTest {
        // Given
        val reminder = StudyReminder(enabled = true, time = LocalTime.of(20, 0))
        val obtain = ObtainStudyReminder(FakeStudyReminderRepository(reminder), FakeReminderNotifier(allowed = false))

        // When
        val status = obtain()

        // Then
        status shouldBe StudyReminderStatus(reminder, canNotify = false)
    }
}
