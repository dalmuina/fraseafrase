package com.dalmuina.fraseafrase.feature.welcome

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests of [HowItWorksRoute] (ADR-0007): the explanation pages shown again from Settings. */
class HowItWorksRouteTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var closeCount = 0

    @Before
    fun showRoute() {
        composeTestRule.setLocalizedContent {
            AppTheme {
                HowItWorksRoute(onClose = { closeCount++ })
            }
        }
    }

    // Scenario: Recorrido completo (spec: welcome)
    @Test
    fun givenFirstPage_whenTappingNextAndGotIt_thenTheSecondPageIsShownAndItCloses() {
        // Given
        composeTestRule.onNodeWithText("Traduce y comprueba").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Saltar").assertCountEquals(0)

        // When
        composeTestRule.onNodeWithText("Siguiente").performClick()

        // Then
        composeTestRule.onNodeWithText("Sube de rango").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Saltar").assertCountEquals(0)
        assertEquals(0, closeCount)

        // When
        composeTestRule.onNodeWithText("Entendido").performClick()

        // Then
        assertEquals(1, closeCount)
    }

    // Scenario: Cómo funciona vuelve a la primera página (spec: welcome)
    @Test
    fun givenSecondPage_whenGoingBack_thenTheFirstPageIsShown() {
        // Given
        composeTestRule.onNodeWithText("Siguiente").performClick()
        composeTestRule.onNodeWithText("Sube de rango").assertIsDisplayed()

        // When
        goBack()

        // Then
        composeTestRule.onNodeWithText("Traduce y comprueba").assertIsDisplayed()
        assertEquals(0, closeCount)
    }

    // Scenario: Cómo funciona vuelve a Ajustes (spec: welcome)
    @Test
    fun givenFirstPage_whenGoingBack_thenItCloses() {
        // Given
        composeTestRule.onNodeWithText("Traduce y comprueba").assertIsDisplayed()

        // When
        goBack()

        // Then
        composeTestRule.waitForIdle()
        assertEquals(1, closeCount)
    }

    /** The system back action. Unlike `Espresso.pressBack()`, it does not need the window to have focus. */
    private fun goBack() {
        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
    }
}
