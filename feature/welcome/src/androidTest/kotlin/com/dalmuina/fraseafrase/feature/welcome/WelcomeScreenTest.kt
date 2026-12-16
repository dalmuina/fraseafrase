package com.dalmuina.fraseafrase.feature.welcome

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** UI tests of the stateless [WelcomeScreen] (ADR-0007): each test builds the state by hand, without a ViewModel. */
class WelcomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val actions = mutableListOf<WelcomeAction>()

    // Scenario: Contenido de la primera página (spec: welcome)
    @Test
    fun givenSpanishInterface_whenShowingTheFirstPage_thenItExplainsHowToPractise() {
        // Given/When
        setScreen(WelcomeUiState(page = WelcomePage.Translate))

        // Then
        composeTestRule.onNodeWithText("Traduce y comprueba").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Lee la frase y tradúcela mentalmente. Después muestra la traducción y marca si ha sido acierto o fallo.",
        ).assertIsDisplayed()
    }

    // Scenario: Contenido de la segunda página (spec: welcome)
    @Test
    fun givenSpanishInterface_whenShowingTheSecondPage_thenItExplainsHowToRankUp() {
        // Given/When
        setScreen(WelcomeUiState(page = WelcomePage.LevelUp))

        // Then
        composeTestRule.onNodeWithText("Sube de rango").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Con 3 aciertos, una frase sube de rango. Un fallo resta un solo acierto. " +
                "No hay plazos diarios: tú decides cuándo generar la sesión siguiente.",
        ).assertIsDisplayed()
    }

    // Requirement: Páginas de la bienvenida, "Siguiente" on the first page (spec: welcome)
    @Test
    fun givenFirstPage_whenTappingNext_thenNextIsSent() {
        setScreen(WelcomeUiState(page = WelcomePage.Translate))

        composeTestRule.onNodeWithText("Siguiente").performClick()

        assertEquals(listOf(WelcomeAction.Next), actions)
    }

    // Requirement: Páginas de la bienvenida, "Saltar" on the first page (spec: welcome)
    @Test
    fun givenFirstPage_whenTappingSkip_thenSkipIsSent() {
        setScreen(WelcomeUiState(page = WelcomePage.Translate))

        composeTestRule.onNodeWithText("Saltar").performClick()

        assertEquals(listOf(WelcomeAction.Skip), actions)
    }

    // Requirement: Páginas de la bienvenida, "Siguiente" and "Saltar" on the second page (spec: welcome)
    @Test
    fun givenSecondPage_whenTappingNextAndSkip_thenBothActionsAreSent() {
        setScreen(WelcomeUiState(page = WelcomePage.LevelUp))

        composeTestRule.onNodeWithText("Siguiente").performClick()
        composeTestRule.onNodeWithText("Saltar").performClick()

        assertEquals(listOf(WelcomeAction.Next, WelcomeAction.Skip), actions)
    }

    // Scenario: Nivel oculto sin idioma (spec: welcome)
    @Test
    fun givenNoSelectedLanguage_whenShowingTheChoicePage_thenTheLevelSelectorIsHidden() {
        // Given/When
        setScreen(choice(selectedTargetLocale = null))

        // Then
        composeTestRule.onNodeWithText("¿Qué quieres aprender?").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Nivel CEFR").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("A1").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("C1").assertCountEquals(0)
    }

    // Scenario: Sin idioma preseleccionado (spec: welcome)
    @Test
    fun givenNoSelectedLanguage_whenShowingTheChoicePage_thenNoneIsChosenAndStartIsDisabled() {
        // Given: de-DE and pt-PT offered, because es-ES is the source language
        setScreen(choice(selectedTargetLocale = null))

        // Then
        composeTestRule.onNodeWithText("Empezar").assertIsNotEnabled()

        // When: the dropdown is opened
        composeTestRule.onNodeWithText("Elige un idioma").performClick()

        // Then
        composeTestRule.onNodeWithText("Deutsch (Deutschland)").assertIsNotSelected()
        composeTestRule.onNodeWithText("Português (Portugal)").assertIsNotSelected()
    }

    // Requirement: Elección del idioma destino, choosing from the dropdown (spec: welcome)
    @Test
    fun givenNoSelectedLanguage_whenChoosingOne_thenSelectLanguageIsSent() {
        setScreen(choice(selectedTargetLocale = null))

        composeTestRule.onNodeWithText("Elige un idioma").performClick()
        composeTestRule.onNodeWithText("Português (Portugal)").performClick()

        assertEquals(listOf(WelcomeAction.SelectLanguage(LanguageTag("pt-PT"))), actions)
    }

    // Requirement: Elección del nivel CEFR and Completar la bienvenida (spec: welcome)
    @Test
    fun givenSelectedLanguage_whenChoosingALevelAndStarting_thenBothActionsAreSent() {
        // Given
        setScreen(choice(selectedTargetLocale = LanguageTag("pt-PT")))
        composeTestRule.onNodeWithText("A1").assertIsSelected()
        composeTestRule.onNodeWithText("Empezar").assertIsEnabled()

        // When
        composeTestRule.onNodeWithText("B1").performClick()
        composeTestRule.onNodeWithText("Empezar").performClick()

        // Then
        assertEquals(listOf(WelcomeAction.SelectCefrLevel(CefrLevel.B1), WelcomeAction.Start), actions)
    }

    // Requirement: Elección del idioma destino, while the catalog is still loading (design.md, Risks)
    @Test
    fun givenLoadingChoice_whenShowingTheChoicePage_thenAProgressIndicatorIsShown() {
        // Given/When
        setScreen(WelcomeUiState(page = WelcomePage.Choose, choice = WelcomeChoiceUiState.Loading))

        // Then
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Empezar").assertIsNotEnabled()
    }

    private fun choice(selectedTargetLocale: LanguageTag?) = WelcomeUiState(
        page = WelcomePage.Choose,
        choice = WelcomeChoiceUiState.Ready(
            availableTargetLocales = listOf(LanguageTag("de-DE"), LanguageTag("pt-PT")),
            selectedTargetLocale = selectedTargetLocale,
            cefrLevel = CefrLevel.A1,
        ),
    )

    private fun setScreen(uiState: WelcomeUiState) {
        composeTestRule.setLocalizedContent {
            AppTheme {
                WelcomeScreen(uiState = uiState, onAction = { actions += it })
            }
        }
    }
}
