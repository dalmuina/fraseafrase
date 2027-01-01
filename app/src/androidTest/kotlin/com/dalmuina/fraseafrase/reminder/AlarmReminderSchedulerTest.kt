package com.dalmuina.fraseafrase.reminder

import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dalmuina.fraseafrase.core.platform.reminder.AlarmReminderScheduler
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * The real alarm adapter, observed through `dumpsys alarm`: the PendingIntent outlives the cancellation of its alarm,
 * so only the alarm manager tells what is scheduled (design D8).
 */
@RunWith(AndroidJUnit4::class)
class AlarmReminderSchedulerTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val scheduler = AlarmReminderScheduler(context)

    // Far enough for the alarm never to fire during the test.
    private val tomorrow = ZonedDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS)

    @Before
    fun setUp() {
        scheduler.cancel()
    }

    @After
    fun tearDown() {
        scheduler.cancel()
    }

    // Scenario: Cambiar la hora sustituye al programado
    @Test
    fun givenAScheduledReminder_whenSchedulingAnotherTime_thenOnlyTheNewOneIsPending() {
        scheduler.schedule(tomorrow)

        scheduler.schedule(tomorrow.minusHours(1))

        assertEquals(listOf(tomorrow.minusHours(1).toInstant().toEpochMilli()), pendingReminderTimes())
    }

    // Scenario: Desactivar cancela
    @Test
    fun givenAScheduledReminder_whenCancelling_thenNoneIsPending() {
        scheduler.schedule(tomorrow)
        assertEquals(1, pendingReminderTimes().size)

        scheduler.cancel()

        assertEquals(emptyList<Long>(), pendingReminderTimes())
    }

    /** Trigger times of the pending alarms of the reminder that belong to the app under test. */
    private fun pendingReminderTimes(): List<Long> {
        val output = ParcelFileDescriptor
            .AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand("dumpsys alarm"))
            .bufferedReader()
            .use { it.readText() }
        val alarm = Regex(
            """RTC_WAKEUP #\d+: Alarm\{\S+ type 0 origWhen (\d+) whenElapsed \d+ """ +
                Regex.escape(context.packageName) +
                """\}\s+tag=\*walarm\*:""" +
                Regex.escape(AlarmReminderScheduler.ACTION_STUDY_REMINDER),
        )
        return alarm.findAll(output).map { it.groupValues[1].toLong() }.toList()
    }
}
