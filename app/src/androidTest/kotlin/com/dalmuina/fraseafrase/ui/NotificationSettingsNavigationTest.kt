package com.dalmuina.fraseafrase.ui

import android.app.Activity
import android.app.Instrumentation
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.dalmuina.fraseafrase.InMemoryWelcomeRepository
import com.dalmuina.fraseafrase.MainActivity
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.reminder.PracticeDayRepository
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderNotifier
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderScheduler
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository
import com.dalmuina.fraseafrase.core.domain.time.Clock
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import com.dalmuina.fraseafrase.core.platform.reminder.LocalizedContext
import com.dalmuina.fraseafrase.core.platform.time.SystemClock
import com.dalmuina.fraseafrase.di.ReminderModule
import com.dalmuina.fraseafrase.di.WelcomeModule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Wiring of the blocked-notifications warning on the real graph (spec `settings-screen`). The reminder ports are
 * replaced so the warning is shown whatever the device permission is. A blocking [Instrumentation.ActivityMonitor]
 * captures the request without opening the system settings.
 */
@UninstallModules(WelcomeModule::class, ReminderModule::class)
@HiltAndroidTest
class NotificationSettingsNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // The welcome is already completed: these tests start on the main screens.
    @BindValue
    @JvmField
    val welcomeRepository: WelcomeRepository = InMemoryWelcomeRepository(completed = true)

    @BindValue
    @JvmField
    val reminderRepository: StudyReminderRepository = object : StudyReminderRepository {
        override suspend fun reminder() = StudyReminder.DEFAULT.copy(enabled = true)

        override suspend fun save(reminder: StudyReminder) = Unit
    }

    @BindValue
    @JvmField
    val reminderNotifier: ReminderNotifier = object : ReminderNotifier {
        override fun canNotify() = false

        override fun notify(targetLocale: LanguageTag) = Unit
    }

    @BindValue
    @JvmField
    val reminderScheduler: ReminderScheduler = object : ReminderScheduler {
        override fun schedule(at: ZonedDateTime) = Unit

        override fun cancel() = Unit
    }

    @BindValue
    @JvmField
    val practiceDayRepository: PracticeDayRepository = object : PracticeDayRepository {
        override suspend fun lastPracticeDay(): LocalDate? = null

        override suspend fun record(day: LocalDate) = Unit
    }

    @BindValue
    @JvmField
    val clock: Clock = SystemClock()

    @BindValue
    @JvmField
    val localizedContext: LocalizedContext =
        LocalizedContext { InstrumentationRegistry.getInstrumentation().targetContext }

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    private val openedForPackages = mutableListOf<String?>()
    private val monitor = object : Instrumentation.ActivityMonitor() {
        override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
            if (intent.action != Settings.ACTION_APP_NOTIFICATION_SETTINGS) return null
            openedForPackages += intent.getStringExtra(Settings.EXTRA_APP_PACKAGE)
            return Instrumentation.ActivityResult(Activity.RESULT_OK, Intent())
        }
    }

    @Before
    fun setUp() {
        hiltRule.inject()
        instrumentation.addMonitor(monitor)
    }

    @After
    fun tearDown() {
        instrumentation.removeMonitor(monitor)
    }

    // Scenario: Abrir los ajustes del sistema (spec: settings-screen)
    @Test
    fun givenBlockedWarning_whenTappingItsButton_thenTheAppNotificationSettingsAreRequestedOnce() {
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).performClick()
        waitForTag(BUTTON_TAG)

        composeTestRule.onNodeWithTag(BUTTON_TAG).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf(instrumentation.targetContext.packageName), openedForPackages)
    }

    // Scenario: Abrir los ajustes del sistema, on a device without that screen (add-study-reminder design D6)
    @Test
    fun givenNoActivityForTheSettings_whenOpeningThem_thenNothingHappens() {
        var requests = 0
        val context: Context = object : ContextWrapper(instrumentation.targetContext) {
            override fun startActivity(intent: Intent) {
                requests++
                throw ActivityNotFoundException()
            }
        }

        context.openNotificationSettings()

        assertEquals(1, requests)
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val NAV_TAG_SETTINGS = "nav-settings"
        const val BUTTON_TAG = "settings-reminder-open-system"
        const val WAIT_TIMEOUT_MILLIS = 10_000L
    }
}
