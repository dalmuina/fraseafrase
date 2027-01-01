package com.dalmuina.fraseafrase.ui

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import com.dalmuina.fraseafrase.InMemoryWelcomeRepository
import com.dalmuina.fraseafrase.MainActivity
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import com.dalmuina.fraseafrase.di.WelcomeModule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import com.dalmuina.fraseafrase.feature.welcome.R as WelcomeR

/** The welcome on the real app (specs `welcome` and `app-navigation`), starting with it not completed. */
@UninstallModules(WelcomeModule::class)
@HiltAndroidTest
class WelcomeNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @BindValue
    @JvmField
    val welcomeRepository: WelcomeRepository = InMemoryWelcomeRepository(completed = false)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // Scenario: Primer arranque (spec: welcome)
    @Test
    fun givenWelcomeNotCompleted_whenLaunching_thenTheFirstPageIsShownWithoutTheBottomBar() {
        waitForText(WelcomeR.string.welcome_translate_title)

        composeTestRule.onNodeWithTag(NAV_TAG_PRACTICE).assertDoesNotExist()
        composeTestRule.onNodeWithTag(NAV_TAG_PROGRESS).assertDoesNotExist()
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).assertDoesNotExist()
    }

    // Scenario: Volver desde la primera página (spec: welcome)
    @Test
    fun givenFirstPage_whenLookingAtTheBackHandlers_thenBackIsNotInterceptedAndTheWelcomeIsNotCompleted() {
        waitForText(WelcomeR.string.welcome_translate_title)

        composeTestRule.runOnIdle {
            assertFalse(composeTestRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
        }
        assertFalse(runBlocking { welcomeRepository.completed.first() })
    }

    // Scenario: Volver desde la elección tras saltar (spec: welcome)
    // Scenario: Volver desde la segunda página (spec: welcome)
    @Test
    fun givenChoiceReachedBySkipping_whenPressingBackTwice_thenTheSecondAndThenTheFirstPageAreShown() {
        skipToChoice()

        Espresso.pressBack()
        waitForText(WelcomeR.string.welcome_level_title)

        Espresso.pressBack()
        waitForText(WelcomeR.string.welcome_translate_title)
    }

    // Scenario: Giro en la página de elección (spec: welcome)
    @Test
    fun givenLanguageAndLevelChosen_whenRecreatingTheActivity_thenThePageAndTheChoiceAreKept() {
        skipToChoice()
        choose(level = "B1")

        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitForIdle()

        waitForText(WelcomeR.string.welcome_choose_title)
        composeTestRule.onNodeWithText(PORTUGUESE).assertIsDisplayed()
        composeTestRule.onNodeWithText("B1").assertIsSelected()
    }

    // Scenario: Completar la bienvenida lleva a la práctica (spec: app-navigation)
    // Scenario: La primera tanda usa lo elegido (spec: welcome)
    @Test
    fun givenLanguageAndLevelChosen_whenTappingStart_thenPracticeShowsAPhraseOfTheChoice() {
        skipToChoice()
        choose(level = "A2")

        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_start)).performClick()

        waitForTag(CEFR_PILL_TAG)
        composeTestRule.onNodeWithTag(NAV_TAG_PRACTICE).assertIsSelected()
        composeTestRule.onNodeWithTag(LANGUAGE_BADGE_TAG).assertContentDescriptionEquals("pt-PT")
        composeTestRule
            .onNode(hasTestTag(CEFR_PILL_TAG) and hasAnyDescendant(hasText("A2")), useUnmergedTree = true)
            .assertExists()
    }

    private fun skipToChoice() {
        waitForText(WelcomeR.string.welcome_translate_title)
        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_skip)).performClick()
        waitForText(WelcomeR.string.welcome_choose_title)
    }

    private fun choose(level: String) {
        waitForText(WelcomeR.string.welcome_language_placeholder)
        composeTestRule.onNodeWithText(getString(WelcomeR.string.welcome_language_placeholder)).performClick()
        composeTestRule.onNodeWithText(PORTUGUESE).performClick()
        waitForText(WelcomeR.string.welcome_cefr_level_label)
        composeTestRule.onNodeWithText(level).performClick()
        composeTestRule.onNodeWithText(level).assertIsSelected()
    }

    private fun getString(@StringRes id: Int): String = composeTestRule.activity.getString(id)

    private fun waitForText(@StringRes id: Int) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithText(getString(id)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val NAV_TAG_PRACTICE = "nav-practice"
        const val NAV_TAG_PROGRESS = "nav-progress"
        const val NAV_TAG_SETTINGS = "nav-settings"
        const val LANGUAGE_BADGE_TAG = "practice_language_badge"
        const val CEFR_PILL_TAG = "practice_cefr_level_pill"
        const val PORTUGUESE = "Português (Portugal)"
        const val WAIT_TIMEOUT_MILLIS = 30_000L
    }
}
