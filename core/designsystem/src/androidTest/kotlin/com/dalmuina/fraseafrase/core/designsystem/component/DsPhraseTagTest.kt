package com.dalmuina.fraseafrase.core.designsystem.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.dalmuina.fraseafrase.core.designsystem.LocalizedContent
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import org.junit.Rule
import org.junit.Test

/** UI tests of [DsNewPhraseBadge] and [DsPackBadge] (add-pack-indicators, design D2). */
class DsPhraseTagTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Scenario: Cada marca tiene icono y texto (phrase-indicators, "Nueva")
    @Test
    fun givenNewPhraseBadge_whenPainting_thenShowsTextAndIcon() {
        composeTestRule.setContent {
            LocalizedContent { AppTheme { DsNewPhraseBadge() } }
        }

        composeTestRule.onNodeWithText("Nueva").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds-new-phrase-badge-icon", useUnmergedTree = true).assertIsDisplayed()
    }

    // Scenario: Cada marca tiene icono y texto (phrase-indicators, "Paquete")
    @Test
    fun givenPackBadge_whenPainting_thenShowsTextAndIcon() {
        composeTestRule.setContent {
            LocalizedContent { AppTheme { DsPackBadge() } }
        }

        composeTestRule.onNodeWithText("Paquete").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds-pack-badge-icon", useUnmergedTree = true).assertIsDisplayed()
    }

    // Scenario: Las dos marcas no comparten icono (phrase-indicators)
    @Test
    fun givenBothBadges_whenPainting_thenIconsHaveDistinctTags() {
        composeTestRule.setContent {
            LocalizedContent {
                AppTheme {
                    DsNewPhraseBadge()
                    DsPackBadge()
                }
            }
        }

        composeTestRule.onNodeWithTag("ds-new-phrase-badge-icon", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("ds-pack-badge-icon", useUnmergedTree = true).assertExists()
    }
}
