package com.dalmuina.fraseafrase.feature.session

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import org.junit.Rule
import org.junit.Test

/** Marcas "Nueva" y "Paquete" de la tarjeta de práctica (spec: phrase-indicators). */
class PracticeSessionIndicatorsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Scenario: Una frase nunca autoevaluada muestra "Nueva" (spec: phrase-indicators; practice-session: Insignia sin
    // rango en nivel 0)
    @Test
    fun givenNewPhrase_whenShowingTheScreen_thenNewBadgeIsShownWithoutUnrankedBadge() {
        // Given / When
        composeTestRule.setScreen(practicing(current = indicatorItem(isNew = true)))

        // Then
        composeTestRule.onNodeWithTag("practice_new_phrase_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nueva").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sin rango").assertDoesNotExist()
    }

    // Scenario: La marca "Nueva" se mantiene al revelar (spec: phrase-indicators)
    @Test
    fun givenNewPhrase_whenRevealed_thenNewBadgeIsStillShown() {
        // Given / When
        composeTestRule.setScreen(practicing(current = indicatorItem(isNew = true), revealed = true))

        // Then
        composeTestRule.onNodeWithTag("practice_new_phrase_badge").assertIsDisplayed()
    }

    // Scenario: Una frase de paquete muestra el nombre de su paquete (spec: phrase-indicators)
    @Test
    fun givenPackPhraseOfLevelTwo_whenShowingTheScreen_thenSilverAndPackNameAreShown() {
        // Given / When
        composeTestRule.setScreen(
            practicing(current = indicatorItem(level = 2, catalogSource = packSource, packName = "Viajes")),
        )

        // Then
        composeTestRule.onNodeWithText("Plata").assertIsDisplayed()
        composeTestRule.onNodeWithTag("practice_pack_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Viajes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Paquete").assertDoesNotExist()
    }

    // Scenario: La marca de paquete se mantiene al revelar (spec: phrase-indicators)
    @Test
    fun givenPackPhrase_whenRevealed_thenPackNameIsStillShown() {
        // Given / When
        composeTestRule.setScreen(
            practicing(current = indicatorItem(catalogSource = packSource, packName = "Viajes"), revealed = true),
        )

        // Then
        composeTestRule.onNodeWithText("Viajes").assertIsDisplayed()
    }

    // Scenario: Una frase de paquete nunca autoevaluada muestra "Nueva" y el nombre (spec: phrase-indicators)
    @Test
    fun givenNewPackPhrase_whenShowingTheScreen_thenNewAndPackNameAreShown() {
        // Given / When
        composeTestRule.setScreen(
            practicing(current = indicatorItem(isNew = true, catalogSource = packSource, packName = "Viajes")),
        )

        // Then
        composeTestRule.onNodeWithTag("practice_new_phrase_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("practice_pack_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Viajes").assertIsDisplayed()
    }

    // Scenario: Una frase de la base no muestra marca de origen (spec: phrase-indicators)
    @Test
    fun givenBasePhrase_whenShowingTheScreen_thenPackBadgeIsNotShown() {
        // Given / When
        composeTestRule.setScreen(practicing(current = indicatorItem(isNew = true)))

        // Then
        composeTestRule.onNodeWithTag("practice_pack_badge").assertDoesNotExist()
    }

    // Scenario: Marca "Nueva" y nombre del paquete en el idioma de la interfaz (spec: phrase-indicators)
    @Test
    fun givenEnglishInterface_whenShowingNewPackPhrase_thenBadgesAreInEnglish() {
        // Given / When
        composeTestRule.setLocalizedContent(languageTag = "en-US") {
            AppTheme {
                PracticeSessionScreen(
                    uiState = practicing(
                        current = indicatorItem(isNew = true, catalogSource = packSource, packName = "Travel"),
                    ),
                    onAction = {},
                )
            }
        }

        // Then
        composeTestRule.onNodeWithText("New").assertIsDisplayed()
        composeTestRule.onNodeWithText("Travel").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Pack", useUnmergedTree = true).assertIsDisplayed()
    }
}
