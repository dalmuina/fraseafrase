package com.dalmuina.fraseafrase.core.designsystem.component

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** UI tests of [DsSegmentedOptions] (ADR-0007, add-welcome-tutorial). */
class DsSegmentedOptionsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val options = listOf("A1", "A2", "B1")

    // Scenario: Cambiar el nivel (welcome-tutorial)
    @Test
    fun givenASelectedOptionWhenShowingThenOnlyThatOneIsSelected() {
        composeTestRule.setContent {
            AppTheme {
                DsSegmentedOptions(options = options, selected = "A2", onSelect = {})
            }
        }

        composeTestRule.onNodeWithText("A2").assertIsSelected()
        composeTestRule.onNodeWithText("A1").assertIsNotSelected()
        composeTestRule.onNodeWithText("B1").assertIsNotSelected()
    }

    // Scenario: Cambiar el nivel (welcome-tutorial)
    @Test
    fun givenOptionsWhenTappingOneThenOnSelectReceivesIt() {
        var selected: String? = null
        composeTestRule.setContent {
            AppTheme {
                DsSegmentedOptions(options = options, selected = "A1", onSelect = { selected = it })
            }
        }

        composeTestRule.onNodeWithText("B1").performClick()

        assertEquals("B1", selected)
    }
}
