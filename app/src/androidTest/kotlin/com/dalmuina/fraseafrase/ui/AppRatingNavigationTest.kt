package com.dalmuina.fraseafrase.ui

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.os.PatternMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.dalmuina.fraseafrase.InMemoryWelcomeRepository
import com.dalmuina.fraseafrase.MainActivity
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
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

/**
 * Wiring of the rate-the-app row on the real graph (spec `settings-screen`). A blocking [Instrumentation.ActivityMonitor]
 * counts the `ACTION_VIEW` without opening Google Play. An [IntentFilter] does not compare the query, so the exact
 * app id is checked by `AppRatingTest` (add-rate-app-link design D5).
 */
@UninstallModules(WelcomeModule::class)
@HiltAndroidTest
class AppRatingNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // The welcome is already completed: these tests start on the main screens.
    @BindValue
    @JvmField
    val welcomeRepository: WelcomeRepository = InMemoryWelcomeRepository(completed = true)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var monitor: Instrumentation.ActivityMonitor

    @Before
    fun setUp() {
        hiltRule.inject()
        val filter = IntentFilter(Intent.ACTION_VIEW).apply {
            addDataScheme("https")
            addDataAuthority("play.google.com", null)
            addDataPath("/store/apps/details", PatternMatcher.PATTERN_LITERAL)
        }
        monitor = instrumentation.addMonitor(filter, Instrumentation.ActivityResult(Activity.RESULT_OK, Intent()), true)
    }

    @After
    fun tearDown() {
        instrumentation.removeMonitor(monitor)
    }

    // Scenario: Tocar la fila abre la ficha de Google Play (spec: settings-screen)
    @Test
    fun givenSettingsScreen_whenTappingTheRateAppRow_thenTheListingIsOpenedOnceAndTheRowStaysOnScreen() {
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).performClick()
        waitForTag(ROW_TAG)

        composeTestRule.onNodeWithTag(ROW_TAG).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, monitor.hits)
        composeTestRule.onNodeWithTag(ROW_TAG).assertExists()
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val NAV_TAG_SETTINGS = "nav-settings"
        const val ROW_TAG = "settings-rate-app"
        const val WAIT_TIMEOUT_MILLIS = 10_000L
    }
}
