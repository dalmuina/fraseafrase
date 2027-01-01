package com.dalmuina.fraseafrase.ui

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.dalmuina.fraseafrase.InMemoryWelcomeRepository
import com.dalmuina.fraseafrase.MainActivity
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import com.dalmuina.fraseafrase.di.WelcomeModule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import org.junit.Rule
import org.junit.Test
import com.dalmuina.fraseafrase.feature.welcome.R as WelcomeR

/** Navigation between Settings and "How it works" (specs `settings-screen` and `welcome`) on the real app. */
@UninstallModules(WelcomeModule::class)
@HiltAndroidTest
class HowItWorksNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @BindValue
    @JvmField
    val welcomeRepository: WelcomeRepository = InMemoryWelcomeRepository(completed = true)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // Scenario: Tocar la fila abre la explicación (spec: settings-screen)
    @Test
    fun givenSettingsScreen_whenTappingTheHowItWorksRow_thenTheFirstPageIsShownWithSettingsSelected() {
        openSettings()

        openHowItWorks()

        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).assertIsSelected()
        composeTestRule.onNodeWithTag(ROW_TAG).assertDoesNotExist()
    }

    // Scenario: Cambiar de pestaña cierra la explicación (spec: settings-screen)
    @Test
    fun givenOpenHowItWorks_whenSelectingProgressAndThenSettings_thenSettingsIsShown() {
        openSettings()
        openHowItWorks()

        composeTestRule.onNodeWithTag(NAV_TAG_PROGRESS).performClick()
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).performClick()

        waitForTag(ROW_TAG)
        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_translate_title)).assertDoesNotExist()
    }

    // Scenario: Cómo funciona vuelve a Ajustes (spec: welcome)
    @Test
    fun givenLastPageOfHowItWorks_whenTappingGotIt_thenSettingsIsShown() {
        openSettings()
        openHowItWorks()
        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_next)).performClick()

        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_done)).performClick()

        waitForTag(ROW_TAG)
        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_level_title)).assertDoesNotExist()
    }

    private fun openSettings() {
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).performClick()
        waitForTag(ROW_TAG)
    }

    private fun openHowItWorks() {
        composeTestRule.onNodeWithTag(ROW_TAG).performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithText(getString(WelcomeR.string.welcome_translate_title))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun getString(@StringRes id: Int): String = composeTestRule.activity.getString(id)

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val NAV_TAG_PROGRESS = "nav-progress"
        const val NAV_TAG_SETTINGS = "nav-settings"
        const val ROW_TAG = "settings-how-it-works"
        const val WAIT_TIMEOUT_MILLIS = 10_000L
    }
}
