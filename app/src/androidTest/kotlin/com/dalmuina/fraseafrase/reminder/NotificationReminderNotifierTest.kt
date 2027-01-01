package com.dalmuina.fraseafrase.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.platform.reminder.LocalizedContext
import com.dalmuina.fraseafrase.core.platform.reminder.NotificationReminderNotifier
import com.dalmuina.fraseafrase.withTranslatedLocale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.util.Locale

private const val CHANNEL_ID = "study_reminder"
private const val TIMEOUT_MILLIS = 5_000L
private const val POLL_MILLIS = 50L

/**
 * The real notification adapter with the permission granted. An app cannot unblock its own channel, so the test that
 * blocks it has to run last (hence the fixed order); Gradle uninstalls the app afterwards, which resets it.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class NotificationReminderNotifierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        clearNotifications()
    }

    @After
    fun tearDown() {
        clearNotifications()
    }

    // Scenario: Idioma destino e idioma de la interfaz
    @Test
    fun givenASpanishInterface_whenNotifyingGerman_thenTheTitleIsInSpanish() {
        notifierFor("es-ES").notify(LanguageTag("de-DE"))

        awaitTitle("Hora de practicar: Deutsch")
    }

    // Scenario: Dispositivo sin idioma traducido
    @Test
    fun givenAJapaneseDevice_whenNotifyingFrench_thenTheTitleIsInEnglish() {
        notifierFor("ja-JP").notify(LanguageTag("fr-FR"))

        awaitTitle("Time to practise: Français")
    }

    // Scenario: No se acumulan
    @Test
    fun givenAnUnopenedReminder_whenNotifyingAgain_thenThereIsOnlyOne() {
        val notifier = notifierFor("es-ES")
        notifier.notify(LanguageTag("de-DE"))
        awaitTitle("Hora de practicar: Deutsch")

        notifier.notify(LanguageTag("fr-FR"))

        awaitTitle("Hora de practicar: Français")
        assertEquals(1, notificationManager.activeNotifications.size)
    }

    // Scenario: Notificaciones bloqueadas (settings-screen)
    @Test
    fun givenTheChannelIsBlocked_whenAskingWhetherItCanNotify_thenItCannot() {
        val notifier = notifierFor("es-ES")
        assertTrue(notifier.canNotify())

        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Study reminder", NotificationManager.IMPORTANCE_NONE),
        )

        assertFalse(notifier.canNotify())
    }

    // The same override the app applies, on top of a device with a single language.
    private fun notifierFor(deviceLanguageTag: String): NotificationReminderNotifier {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(deviceLanguageTag))
        val device = context.createConfigurationContext(configuration)
        return NotificationReminderNotifier(context, LocalizedContext { device.withTranslatedLocale() })
    }

    // Posting and cancelling are asynchronous in the system server, and it offers nothing to wait on.
    private fun awaitTitle(title: String) {
        awaitUntil("a notification titled '$title'") {
            notificationManager.activeNotifications.any {
                it.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() == title
            }
        }
    }

    private fun clearNotifications() {
        notificationManager.cancelAll()
        awaitUntil("no notifications") { notificationManager.activeNotifications.isEmpty() }
    }

    private fun awaitUntil(expected: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
        while (!condition()) {
            assertTrue("Timed out waiting for $expected", SystemClock.uptimeMillis() < deadline)
            SystemClock.sleep(POLL_MILLIS)
        }
    }
}
