package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

/**
 * Tests de UI de [SettingsScreen] (ADR-0007). La pantalla es sin estado, así que cada test construye el estado a
 * mano, sin ViewModel.
 */
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Scenario: Se muestran los ajustes guardados (spec: settings-screen)
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenLevelAndBatchSizeAreDisplayed() {
        // Given/When: la pantalla muestra el nivel CEFR B1 y N igual a 25
        setScreen(loaded(cefrLevel = CefrLevel.B1, batchSizeText = "25"))

        // Then: se muestran ambos valores
        composeTestRule.onNodeWithText("B1").assertIsDisplayed()
        composeTestRule.onNodeWithText("25").assertIsDisplayed()
    }

    // Scenario: no hay escenario de spec propio; cubre las tareas 4.1/4.2 (remove-settings-save-button):
    // ya no existe ningún botón "Guardar" ni su icono, porque cada edición se autoguarda (grupo 3).
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenThereIsNoSaveButton() {
        // Given/When: la pantalla muestra los ajustes cargados
        setScreen(loaded())

        // Then: no hay ningún texto, testTag de botón ni testTag de icono de "Guardar"
        composeTestRule.onAllNodesWithText("Guardar").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("settings_save_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("settings_save_icon", useUnmergedTree = true).assertCountEquals(0)
    }

    // Scenario: El control de disminuir se deshabilita en el mínimo (spec: settings-screen)
    @Test
    fun givenBatchSizeAtMinimum_whenShowingTheScreen_thenDecreaseButtonIsDisabled() {
        // Given/When: la pantalla muestra el tamaño de tanda en el mínimo (10)
        setScreen(loaded(batchSizeText = "10"))

        // Then: el control de disminuir está deshabilitado
        composeTestRule.onNodeWithContentDescription("Disminuir tamaño de tanda").assertIsNotEnabled()
    }

    // Scenario: El control de aumentar se deshabilita en el máximo (spec: settings-screen)
    @Test
    fun givenBatchSizeAtMaximum_whenShowingTheScreen_thenIncreaseButtonIsDisabled() {
        // Given/When: la pantalla muestra el tamaño de tanda en el máximo (30)
        setScreen(loaded(batchSizeText = "30"))

        // Then: el control de aumentar está deshabilitado
        composeTestRule.onNodeWithContentDescription("Aumentar tamaño de tanda").assertIsNotEnabled()
    }

    // Scenario: El control de disminuir se reactiva por encima del mínimo (spec: settings-screen)
    @Test
    fun givenBatchSizeAboveMinimum_whenTypingAValue_thenDecreaseButtonIsEnabled() {
        // Given: la pantalla muestra el tamaño de tanda en el mínimo (10)
        var uiState: SettingsUiState by mutableStateOf(loaded(batchSizeText = "10"))
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = uiState,
                    onAction = { action ->
                        if (action is SettingsAction.ChangeBatchSizeText) {
                            uiState = loaded(batchSizeText = action.text)
                        }
                    },
                )
            }
        }

        // When: el usuario escribe 15 como tamaño de tanda
        composeTestRule.onNodeWithText("10").performTextReplacement("15")

        // Then: el control de disminuir deja de estar deshabilitado
        composeTestRule.onNodeWithContentDescription("Disminuir tamaño de tanda").assertIsEnabled()
    }

    // Scenario: Elegir un nivel CEFR de la lista (spec: settings-screen) - selector segmentado accesible como
    // grupo de radio (design.md - Risks/Trade-offs)
    @Test
    fun givenCefrLevelSelector_whenShowingTheScreen_thenItIsASelectableRadioGroup() {
        // Given/When: la pantalla se muestra con el nivel B1 seleccionado
        setScreen(loaded(cefrLevel = CefrLevel.B1))

        // Then: el contenedor de los cinco niveles es un grupo de selección única
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
            .assertExists()

        // Then: el botón del nivel seleccionado tiene rol de radio y está marcado como seleccionado
        composeTestRule.onNodeWithText("B1")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()

        // Then: un botón no seleccionado también tiene rol de radio, pero no está marcado como seleccionado
        composeTestRule.onNodeWithText("A1")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
    }

    // Scenario: Elegir un nivel CEFR de la lista (spec: settings-screen) - botones propios de 52dp en vez de
    // SegmentedButtonRow (design.md decisión 4, adopt-reference-mock-ui)
    @Test
    fun givenCefrLevelSelector_whenShowingTheScreen_thenEachButtonUsesTheSettingsControlHeight() {
        // Given: se captura la altura de control esperada para los ajustes del tema actual
        var expectedHeightDp = 0f
        composeTestRule.setLocalizedContent {
            AppTheme {
                expectedHeightDp = AppTheme.dimensions.settingsControlHeight.value
                // When: se muestra la pantalla con el nivel B1 seleccionado
                SettingsScreen(uiState = loaded(cefrLevel = CefrLevel.B1), onAction = {})
            }
        }

        // Then: la altura del botón de nivel seleccionado coincide con el control de 52dp del mock, no con la
        // altura por defecto de SegmentedButtonRow
        val bounds = composeTestRule.onNodeWithText("B1").getBoundsInRoot()
        val actualHeightDp = (bounds.bottom - bounds.top).value
        assertEquals(expectedHeightDp, actualHeightDp, BOUNDS_TOLERANCE)
    }

    // Scenario: estilo de etiqueta pequeña compartido para insignias y nivel CEFR (design D4,
    // fix-style-pass-two)
    @Test
    fun givenCefrLevelChip_whenShowingTheScreen_thenLabelUsesLabelMediumTypography() {
        // Given: se captura el tamaño de fuente esperado para labelMedium del tema actual
        var expectedFontSize: TextUnit = TextUnit.Unspecified
        composeTestRule.setLocalizedContent {
            AppTheme {
                expectedFontSize = MaterialTheme.typography.labelMedium.fontSize
                // When: se muestra la pantalla con el nivel CEFR B1 seleccionado
                SettingsScreen(uiState = loaded(cefrLevel = CefrLevel.B1), onAction = {})
            }
        }

        // Then: el tamaño de fuente de la etiqueta del chip coincide con labelMedium
        val layoutResults = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText("B1")
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layoutResults)

        assertEquals(expectedFontSize, layoutResults.first().layoutInput.style.fontSize)
    }

    // Scenario: Los controles se alinean con el campo de texto sin error visible (spec: settings-screen,
    // fix-ui-pass-three)
    @Test
    fun givenNoBatchSizeError_whenShowingTheScreen_thenStepperButtonsAlignWithTextFieldTop() {
        // Given/When: la pantalla muestra un tamaño de tanda válido, sin texto de error visible
        setScreen(loaded(batchSizeText = "20", isBatchSizeValid = true))

        // Then: el borde superior de los controles de disminuir y aumentar coincide con el del campo de texto
        val textFieldTop = composeTestRule.onNodeWithText("20").getBoundsInRoot().top
        val decreaseTop = composeTestRule.onNodeWithContentDescription("Disminuir tamaño de tanda")
            .getBoundsInRoot().top
        val increaseTop = composeTestRule.onNodeWithContentDescription("Aumentar tamaño de tanda")
            .getBoundsInRoot().top

        assertEquals(textFieldTop.value, decreaseTop.value, BOUNDS_TOLERANCE)
        assertEquals(textFieldTop.value, increaseTop.value, BOUNDS_TOLERANCE)
    }

    // Scenario: Los controles se mantienen alineados cuando el campo muestra el texto de error (spec:
    // settings-screen, fix-ui-pass-three)
    @Test
    fun givenBatchSizeErrorVisible_whenShowingTheScreen_thenStepperButtonsAlignWithTextFieldTop() {
        // Given/When: la pantalla muestra un tamaño de tanda no válido, con su texto de error visible
        setScreen(loaded(batchSizeText = "5", isBatchSizeValid = false))

        // Then: el borde superior de los controles de disminuir y aumentar sigue coincidiendo con el del
        // campo de texto
        val textFieldTop = composeTestRule.onNodeWithText("5").getBoundsInRoot().top
        val decreaseTop = composeTestRule.onNodeWithContentDescription("Disminuir tamaño de tanda")
            .getBoundsInRoot().top
        val increaseTop = composeTestRule.onNodeWithContentDescription("Aumentar tamaño de tanda")
            .getBoundsInRoot().top

        assertEquals(textFieldTop.value, decreaseTop.value, BOUNDS_TOLERANCE)
        assertEquals(textFieldTop.value, increaseTop.value, BOUNDS_TOLERANCE)
    }

    // B6b finding 5 (fix-settings-layout): the batch size field is as tall as the stepper buttons
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenBatchSizeFieldIsAsTallAsTheStepperButtons() {
        // Given/When: la pantalla muestra un tamaño de tanda válido
        setScreen(loaded(batchSizeText = "20", isBatchSizeValid = true))

        // Then: el campo y el botón de disminuir tienen la misma altura
        val textFieldBounds = composeTestRule.onNodeWithText("20").getBoundsInRoot()
        val decreaseBounds = composeTestRule.onNodeWithContentDescription("Disminuir tamaño de tanda")
            .getBoundsInRoot()

        assertEquals(
            (decreaseBounds.bottom - decreaseBounds.top).value,
            (textFieldBounds.bottom - textFieldBounds.top).value,
            BOUNDS_TOLERANCE,
        )
    }

    // B6b finding 5 (fix-settings-layout): the error moves below the stepper and is still shown
    @Test
    fun givenAnInvalidBatchSize_whenShowingTheScreen_thenTheErrorTextIsShownBelowTheStepper() {
        // Given/When: la pantalla muestra un tamaño de tanda no válido
        setScreen(loaded(batchSizeText = "5", isBatchSizeValid = false))

        // Then: el texto de error aparece debajo del campo
        val error = composeTestRule.onNodeWithText("Debe ser un número entero entre 10 y 30")
            .performScrollTo()
            .assertIsDisplayed()
            .getBoundsInRoot()
        val textFieldBottom = composeTestRule.onNodeWithText("5").getBoundsInRoot().bottom
        assertTrue(error.top >= textFieldBottom)
    }

    // B6b finding 5 (fix-settings-layout): the language card has a title like the other cards
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenTheLanguageCardHasATitle() {
        // Given/When: la pantalla cargada
        setScreen(loaded())

        // Then: la tarjeta de idioma muestra su título
        composeTestRule.onNodeWithText("Idioma que aprendes").assertIsDisplayed()
    }

    // Scenario: Estilo de tarjeta del selector de idioma destino (spec: settings-screen) - cubre las
    // tareas 4.3/4.4 (remove-settings-save-button): el selector de idioma destino tiene el mismo fondo
    // que las tarjetas de nivel CEFR y de tamaño de tanda, en vez de quedar suelto sobre el fondo de la
    // pantalla.
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenLanguageSelectorHasTheSameCardBackgroundAsCefrCard() {
        // Given: la pantalla muestra los ajustes cargados, con el fondo de tarjeta del tema actual
        var expectedCardColor: Color = Color.Unspecified
        composeTestRule.setLocalizedContent {
            AppTheme {
                expectedCardColor = MaterialTheme.colorScheme.surface
                // When: se muestra la pantalla
                SettingsScreen(uiState = loaded(), onAction = {})
            }
        }

        // Then: el fondo pintado de la tarjeta del selector de idioma coincide con el de la tarjeta de
        // nivel CEFR, ambos con el mismo color de fondo de tarjeta
        val languageCardBackground = cardBackgroundColor("settings_language_card")
        val cefrCardBackground = cardBackgroundColor("settings_cefr_card")

        assertSolidColor(expectedCardColor, languageCardBackground)
        assertSolidColor(expectedCardColor, cefrCardBackground)
    }

    // Scenario: no hay escenario de spec propio; corrección visual del hallazgo 6 de la tarea 11.3
    // (adopt-reference-mock-ui, tarea 12.5): faltan los textos de ayuda bajo "Nivel CEFR" y "Tamaño
    // de tanda" que sí aparecen en el mock.
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenHelpTextsAreDisplayed() {
        // Given/When: la pantalla muestra los ajustes cargados
        setScreen(loaded())

        // Then: se muestran los textos de ayuda del nivel CEFR y del tamaño de tanda
        composeTestRule.onNodeWithText("Elige tu nivel. Solo verás frases de este nivel.")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Mínimo 10 frases por sesión.").assertIsDisplayed()
    }

    // Scenario: la cabecera usa el mismo patrón de título grande que Practicar, sin TopAppBar
    // (design D7, fix-redesign-ui-mismatches)
    @Test
    fun givenLoadedSettings_whenShowingTheScreen_thenTitleUsesHeadlineLargeTypography() {
        // Given: se captura el tamaño de fuente esperado para headlineLarge del tema actual
        var expectedFontSize: TextUnit = TextUnit.Unspecified
        composeTestRule.setLocalizedContent {
            AppTheme {
                expectedFontSize = MaterialTheme.typography.headlineLarge.fontSize
                // When: se muestra la pantalla con ajustes cargados
                SettingsScreen(uiState = loaded(), onAction = {})
            }
        }

        // Then: el tamaño de fuente del título "Ajustes" coincide con headlineLarge, no con la
        // tipografía pequeña por defecto de TopAppBar
        val layoutResults = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText("Ajustes")
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layoutResults)

        assertEquals(expectedFontSize, layoutResults.first().layoutInput.style.fontSize)
    }

    // Scenario: Elegir un idioma destino de la lista (spec: settings-screen)
    @Test
    fun givenActiveLanguage_whenShowingTheScreen_thenTheLanguageDropdownShowsItPreselected() {
        // Given/When: la pantalla muestra pt-PT como idioma activo entre pt-PT y en-GB disponibles
        setScreen(
            loaded(
                activeTargetLocale = LanguageTag("pt-PT"),
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            ),
        )

        // Then: el desplegable de idioma muestra el nombre de pt-PT preseleccionado
        composeTestRule.onNodeWithText("Português (Portugal)").assertIsDisplayed()
    }

    // Scenario: Elegir un idioma destino de la lista (spec: settings-screen) - es-ES disponible entre
    // los idiomas destino (add-spanish-target-language)
    @Test
    fun givenEsEsAvailable_whenShowingTheScreen_thenTheLanguageDropdownShowsItsSpanishName() {
        // Given/When: la pantalla muestra pt-PT como idioma activo con pt-PT, en-GB y es-ES disponibles
        setScreen(
            loaded(
                activeTargetLocale = LanguageTag("pt-PT"),
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB"), LanguageTag("es-ES")),
            ),
        )

        // When: el usuario abre el desplegable (su opción de es-ES solo se compone expandido)
        composeTestRule.onNodeWithText("Português (Portugal)").performClick()

        // Then: el desplegable de idioma muestra el nombre de es-ES entre sus opciones
        composeTestRule.onNodeWithText("Español (España)").assertIsDisplayed()
    }

    // Scenario: Elegir un idioma destino de la lista (spec: settings-screen) - it-IT, en-GB, de-DE,
    // fr-FR y ru-RU disponibles entre los idiomas destino (add-multilingual-sources)
    @Test
    fun givenNewTargetLanguagesAvailable_whenShowingTheScreen_thenTheLanguageDropdownShowsTheirNames() {
        // Given/When: la pantalla muestra pt-PT como idioma activo con los 7 idiomas disponibles
        setScreen(
            loaded(
                activeTargetLocale = LanguageTag("pt-PT"),
                availableTargetLocales = listOf(
                    LanguageTag("pt-PT"),
                    LanguageTag("es-ES"),
                    LanguageTag("it-IT"),
                    LanguageTag("en-GB"),
                    LanguageTag("de-DE"),
                    LanguageTag("fr-FR"),
                    LanguageTag("ru-RU"),
                ),
            ),
        )

        // When: el usuario abre el desplegable (las opciones solo se componen expandido)
        composeTestRule.onNodeWithText("Português (Portugal)").performClick()

        // Then: el desplegable de idioma muestra el nombre de cada uno de los 5 idiomas nuevos
        composeTestRule.onNodeWithText("Italiano (Italia)").assertIsDisplayed()
        composeTestRule.onNodeWithText("English (UK)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Deutsch (Deutschland)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Français (France)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Русский (Россия)").assertIsDisplayed()
    }

    // Scenario: El desplegable de destino excluye el idioma de origen (spec: settings-screen)
    @Test
    fun givenStateWithoutSourceLanguage_whenOpeningTheDropdown_thenSourceLanguageIsNotListed() {
        // Given: el estado ofrece pt-PT y en-GB (es-ES es el origen y no viene en la lista)
        setScreen(
            loaded(
                activeTargetLocale = LanguageTag("pt-PT"),
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            ),
        )

        // When: el usuario abre el desplegable
        composeTestRule.onNodeWithText("Português (Portugal)").performClick()

        // Then: aparece English (UK) y no Español (España)
        composeTestRule.onNodeWithText("English (UK)").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Español (España)").assertCountEquals(0)
    }

    // Scenario: El icono muestra el idioma activo en Ajustes (spec: language-indicator)
    @Test
    fun givenActiveTargetLocaleEnGb_whenShowingTheScreen_thenTheLanguageBadgeIsDisplayed() {
        // Given/When: la cabecera muestra el idioma destino activo en-GB
        setScreen(loaded(activeTargetLocale = LanguageTag("en-GB")))

        // Then: la cabecera muestra el icono circular correspondiente a en-GB
        composeTestRule.onNodeWithContentDescription("en-GB").assertIsDisplayed()
    }

    // Scenario: Tocar el icono estando ya en Ajustes no hace nada (spec: language-indicator)
    @Test
    fun givenSettingsLoaded_whenTappingTheLanguageBadge_thenOnNavigateToSettingsIsInvoked() {
        // Given: la pantalla de Ajustes abierta, con un callback de navegación a Ajustes
        var navigatedToSettings = false
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded(),
                    onAction = {},
                    onNavigateToSettings = { navigatedToSettings = true },
                )
            }
        }

        // When: el usuario toca el icono circular del idioma activo
        composeTestRule.onNodeWithContentDescription("pt-PT").performClick()

        // Then: la aplicación sigue mostrando la pantalla de Ajustes (no hace nada más)
        assertTrue(navigatedToSettings)
    }

    // Scenario: Ajustes en francés (spec: interface-localization)
    @Test
    fun givenFrenchInterface_whenShowingTheScreen_thenCefrLevelLabelIsInFrench() {
        // Given/When: la pantalla se muestra con la interfaz en francés
        setScreen(loaded(), languageTag = "fr-FR")

        // Then: la etiqueta del nivel es "Niveau CECRL"
        composeTestRule.onNodeWithText("Niveau CECRL").assertIsDisplayed()
    }

    // Scenario: Inglés de otra región (spec: interface-localization)
    @Test
    fun givenEnUsDevice_whenShowingTheScreen_thenTitleIsInEnglish() {
        // Given/When: el único idioma es en-US
        setScreen(loaded(), languageTag = "en-US")

        // Then: el título es "Settings"
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    // Scenario: Portugués de Brasil (spec: interface-localization)
    @Test
    fun givenPtBrDevice_whenShowingTheScreen_thenTitleIsInPortuguese() {
        // Given/When: el único idioma es pt-BR
        setScreen(loaded(), languageTag = "pt-BR")

        // Then: el título es "Definições"
        composeTestRule.onNodeWithText("Definições").assertIsDisplayed()
    }

    // Scenario: Idioma sin traducción (spec: interface-localization)
    @Test
    fun givenUntranslatedLanguageDevice_whenShowingTheScreen_thenTitleIsInEnglish() {
        // Given/When: el único idioma es ja-JP, sin traducción
        setScreen(loaded(), languageTag = "ja-JP")

        // Then: el título es "Settings"
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    // Scenario: Español de otra región (spec: interface-localization)
    @Test
    fun givenEsMxDevice_whenShowingTheScreen_thenTitleIsInSpanish() {
        // Given/When: el único idioma es es-MX
        setScreen(loaded(), languageTag = "es-MX")

        // Then: el título es "Ajustes"
        composeTestRule.onNodeWithText("Ajustes").assertIsDisplayed()
    }

    // Scenario: Los nombres de los idiomas no se traducen (spec: interface-localization)
    @Test
    fun givenGermanInterface_whenOpeningTheDropdown_thenPortugueseKeepsItsNativeName() {
        // Given: la interfaz en alemán, con en-GB activo y pt-PT entre los disponibles
        setScreen(
            loaded(
                activeTargetLocale = LanguageTag("en-GB"),
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            ),
            languageTag = "de-DE",
        )
        composeTestRule.onNodeWithText("Einstellungen").assertIsDisplayed()

        // When: se muestra el selector de idioma destino
        composeTestRule.onNodeWithText("English (UK)").performClick()

        // Then: la opción de portugués muestra su nombre sin traducir
        composeTestRule.onNodeWithText("Português (Portugal)").assertIsDisplayed()
    }

    // Scenario: Sin paquetes desbloqueados no hay sección (spec: settings-screen)
    @Test
    fun givenNoUnlockedPack_whenShowingTheScreen_thenThereIsNoSourcesSection() {
        // Given/When: solo la base como opción del filtro
        setScreen(loaded().copy(sourceOptions = listOf(baseOption())))

        // Then: la sección no aparece
        composeTestRule.onAllNodesWithText("Fuentes de frases").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("source_switch_base").assertCountEquals(0)
    }

    // Scenario: Con un paquete desbloqueado aparece la sección (spec: settings-screen)
    @Test
    fun givenAnUnlockedPack_whenShowingTheScreen_thenBaseAndPackSwitchesAreShownOnInOrder() {
        // Given/When: la base y "Viajes", ambas activas
        setScreen(loaded().copy(sourceOptions = listOf(baseOption(), packOption())))

        // Then: la sección muestra la base y después "Viajes", ambos activados
        composeTestRule.onNodeWithText("Fuentes de frases").performScrollTo().assertIsDisplayed()
        val base = composeTestRule.onNodeWithTag("source_switch_base").performScrollTo()
        base.assertTextContains("Frases base").assertIsOn()
        val pack = composeTestRule.onNodeWithTag("source_switch_p1").performScrollTo()
        pack.assertTextContains("Viajes").assertIsOn()
        assertTrue(base.getUnclippedBoundsInRoot().top < pack.getUnclippedBoundsInRoot().top)
    }

    // Scenario: Un paquete pendiente no aparece (spec: settings-screen)
    @Test
    fun givenAPendingPackLeftOutOfTheOptions_whenShowingTheScreen_thenOnlyBaseAndUnlockedPackAreShown() {
        // Given/When: las opciones ya calculadas no incluyen el paquete pendiente p2
        setScreen(loaded().copy(sourceOptions = listOf(baseOption(), packOption())))

        // Then: solo están los interruptores de la base y de p1
        composeTestRule.onNodeWithTag("source_switch_base").assertExists()
        composeTestRule.onNodeWithTag("source_switch_p1").assertExists()
        composeTestRule.onAllNodesWithTag("source_switch_p2").assertCountEquals(0)
    }

    // Requirement: Cambiar un interruptor de fuente (spec: settings-screen)
    @Test
    fun givenASingleActiveSource_whenShowingTheScreen_thenOnlyItsSwitchIsDisabled() {
        // Given/When: la base desactivada y "Viajes" como única fuente activa
        setScreen(
            loaded().copy(
                sourceOptions = listOf(
                    baseOption(isActive = false),
                    packOption(canDeactivate = false),
                ),
            ),
        )

        // Then: el de "Viajes" está activado y deshabilitado; el de la base, desactivado y habilitado
        composeTestRule.onNodeWithTag("source_switch_p1").assertIsOn().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("source_switch_base").assertIsOff().assertIsEnabled()
    }

    // B6b finding 8 (fix-settings-layout): the locked switch explains why it cannot be turned off
    @Test
    fun givenASingleActiveSource_whenShowingTheScreen_thenOnlyItsRowExplainsTheLock() {
        // Given/When: la base desactivada y "Viajes" como única fuente activa
        setScreen(
            loaded().copy(
                sourceOptions = listOf(
                    baseOption(isActive = false),
                    packOption(canDeactivate = false),
                ),
            ),
        )

        // Then: solo la fila de "Viajes" dice que debe quedar una fuente activa
        composeTestRule.onNodeWithTag("source_switch_p1")
            .performScrollTo()
            .assertTextContains("Debe quedar al menos una fuente activa")
        composeTestRule.onAllNodesWithText("Debe quedar al menos una fuente activa").assertCountEquals(1)
    }

    // B6b finding 8 (fix-settings-layout): with several active sources there is no lock hint
    @Test
    fun givenSeveralActiveSources_whenShowingTheScreen_thenNoRowExplainsALock() {
        // Given/When: la base y "Viajes", ambas activas y desactivables
        setScreen(loaded().copy(sourceOptions = listOf(baseOption(), packOption())))

        // Then: no aparece el aviso
        composeTestRule.onAllNodesWithText("Debe quedar al menos una fuente activa").assertCountEquals(0)
    }

    // Scenario: Desactivar la base (spec: settings-screen)
    @Test
    fun givenBaseActive_whenClickingItsSwitch_thenToggleSourceIsEmitted() {
        // Given: la sección con la base y "Viajes" activadas
        val actions = mutableListOf<SettingsAction>()
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded().copy(sourceOptions = listOf(baseOption(), packOption())),
                    onAction = { actions += it },
                )
            }
        }

        // When: el usuario pulsa el interruptor de la base
        composeTestRule.onNodeWithTag("source_switch_base").performScrollTo().performClick()

        // Then: se emite la desactivación de la base
        assertEquals(listOf(SettingsAction.ToggleSource(PhraseSource.Base, false)), actions)
    }

    // Scenario: Registro vacío (spec: settings-screen)
    @Test
    fun givenNoRegisteredPacks_whenShowingTheScreen_thenThereIsNoPackStoreRow() {
        // Given/When: la pantalla con el registro de paquetes vacío
        setScreen(loaded())

        // Then: la fila de la tienda no aparece
        composeTestRule.onAllNodesWithTag("settings-pack-store").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Paquetes de frases").assertCountEquals(0)
    }

    // Scenario: Registro con paquetes (spec: settings-screen)
    @Test
    fun givenRegisteredPacks_whenShowingTheScreen_thenThePackStoreRowAppears() {
        // Given/When: la pantalla con paquetes en el registro
        setScreen(loaded().copy(showPackStore = true))

        // Then: aparece la fila "Paquetes de frases"
        composeTestRule.onNodeWithTag("settings-pack-store")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Paquetes de frases")
    }

    // Scenario: Tocar la fila abre la tienda (spec: settings-screen)
    @Test
    fun givenThePackStoreRow_whenClickingIt_thenOpeningTheStoreIsRequested() {
        // Given: la pantalla con la fila de la tienda
        var openRequests = 0
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded().copy(showPackStore = true),
                    onAction = {},
                    onOpenPackStore = { openRequests++ },
                )
            }
        }

        // When: el usuario toca la fila
        composeTestRule.onNodeWithTag("settings-pack-store").performScrollTo().performClick()

        // Then: se pide abrir la tienda
        assertEquals(1, openRequests)
    }

    // Scenario: La fila aparece sin paquetes (spec: settings-screen)
    @Test
    fun givenNoRegisteredPacks_whenShowingTheScreen_thenThePrivacyPolicyRowAppears() {
        // Given/When: la pantalla con el registro de paquetes vacío
        setScreen(loaded())

        // Then: aparece la fila "Política de privacidad"
        composeTestRule.onNodeWithTag("settings-privacy-policy")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Política de privacidad")
    }

    // Scenario: La fila es la última (spec: settings-screen)
    @Test
    fun givenRegisteredPacks_whenShowingTheScreen_thenThePrivacyPolicyRowIsBelowThePackStoreRow() {
        // Given/When: la pantalla con paquetes en el registro
        setScreen(loaded().copy(showPackStore = true))

        // Then: la política queda debajo de la tienda
        // (both bounds are read after the last scroll, so they share one scroll offset)
        val store = composeTestRule.onNodeWithTag("settings-pack-store")
        val policy = composeTestRule.onNodeWithTag("settings-privacy-policy")
        store.performScrollTo()
        policy.performScrollTo()
        assertTrue(policy.getUnclippedBoundsInRoot().top >= store.getUnclippedBoundsInRoot().bottom)
    }

    // Scenario: Tocar la fila abre la política (spec: settings-screen)
    @Test
    fun givenThePrivacyPolicyRow_whenClickingIt_thenOpeningThePolicyIsRequestedOnce() {
        // Given: la pantalla con la fila de la política
        var openRequests = 0
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded(),
                    onAction = {},
                    onOpenPrivacyPolicy = { openRequests++ },
                )
            }
        }

        // When: el usuario toca la fila
        composeTestRule.onNodeWithTag("settings-privacy-policy").performScrollTo().performClick()

        // Then: se pide abrir la política una sola vez
        assertEquals(1, openRequests)
    }

    // Scenario: Cómo funciona aparece sin paquetes (spec: settings-screen)
    @Test
    fun givenNoRegisteredPacks_whenShowingTheScreen_thenTheHowItWorksRowIsJustAboveTheRateAppRow() {
        // Given/When: the screen with an empty pack registry
        setScreen(loaded())

        // Then: "Cómo funciona" is above the rate app row
        val howItWorks = composeTestRule.onNodeWithTag("settings-how-it-works")
        val rateApp = composeTestRule.onNodeWithTag("settings-rate-app")
        howItWorks.performScrollTo()
        rateApp.performScrollTo()
        howItWorks.assertTextContains("Cómo funciona")
        assertTrue(rateApp.getUnclippedBoundsInRoot().top >= howItWorks.getUnclippedBoundsInRoot().bottom)
    }

    // Scenario: Cómo funciona va debajo de la tienda (spec: settings-screen)
    @Test
    fun givenRegisteredPacks_whenShowingTheScreen_thenTheHowItWorksRowIsBetweenTheStoreAndTheRateAppRows() {
        // Given/When: the screen with packs in the registry
        setScreen(loaded().copy(showPackStore = true))

        // Then: the store, "Cómo funciona" and the rate app rows appear in that order
        // (all bounds are read after the last scroll, so they share one scroll offset)
        val store = composeTestRule.onNodeWithTag("settings-pack-store")
        val howItWorks = composeTestRule.onNodeWithTag("settings-how-it-works")
        val rateApp = composeTestRule.onNodeWithTag("settings-rate-app")
        store.performScrollTo()
        howItWorks.performScrollTo()
        rateApp.performScrollTo()
        assertTrue(howItWorks.getUnclippedBoundsInRoot().top >= store.getUnclippedBoundsInRoot().bottom)
        assertTrue(rateApp.getUnclippedBoundsInRoot().top >= howItWorks.getUnclippedBoundsInRoot().bottom)
    }

    // Scenario: Valorar la app aparece sin paquetes (spec: settings-screen)
    @Test
    fun givenNoRegisteredPacks_whenShowingTheScreen_thenTheRateAppRowIsBetweenHowItWorksAndThePolicy() {
        // Given/When: the screen with an empty pack registry
        setScreen(loaded())

        // Then: "Valorar la app" is between "Cómo funciona" and the privacy policy
        // (all bounds are read after the last scroll, so they share one scroll offset)
        val howItWorks = composeTestRule.onNodeWithTag("settings-how-it-works")
        val rateApp = composeTestRule.onNodeWithTag("settings-rate-app")
        val policy = composeTestRule.onNodeWithTag("settings-privacy-policy")
        howItWorks.performScrollTo()
        rateApp.performScrollTo()
        policy.performScrollTo()
        rateApp.assertTextContains("Valorar la app")
        assertTrue(rateApp.getUnclippedBoundsInRoot().top >= howItWorks.getUnclippedBoundsInRoot().bottom)
        assertTrue(policy.getUnclippedBoundsInRoot().top >= rateApp.getUnclippedBoundsInRoot().bottom)
    }

    // Scenario: Tocar la fila abre la ficha de Google Play (spec: settings-screen)
    @Test
    fun givenTheRateAppRow_whenClickingIt_thenOpeningTheRatingIsRequestedOnce() {
        // Given: the settings screen is open
        var openRequests = 0
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded(),
                    onAction = {},
                    onOpenAppRating = { openRequests++ },
                )
            }
        }

        // When: the user taps the "Valorar la app" row
        composeTestRule.onNodeWithTag("settings-rate-app").performScrollTo().performClick()

        // Then: opening the Google Play listing is requested exactly once
        assertEquals(1, openRequests)
    }

    // Scenario: Tocar la fila abre la explicación (spec: settings-screen)
    @Test
    fun givenTheHowItWorksRow_whenClickingIt_thenOpeningTheExplanationIsRequestedOnce() {
        // Given: the settings screen is open
        var openRequests = 0
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded(),
                    onAction = {},
                    onOpenHowItWorks = { openRequests++ },
                )
            }
        }

        // When: the user taps the "Cómo funciona" row
        composeTestRule.onNodeWithTag("settings-how-it-works").performScrollTo().performClick()

        // Then: opening the explanation is requested exactly once
        assertEquals(1, openRequests)
    }

    private fun baseOption(isActive: Boolean = true) =
        SourceFilterOption(PhraseSource.Base, packName = null, isActive = isActive, canDeactivate = true)

    private fun packOption(canDeactivate: Boolean = true) = SourceFilterOption(
        PhraseSource.Pack(PackId("p1")),
        packName = "Viajes",
        isActive = true,
        canDeactivate = canDeactivate,
    )

    private fun setScreen(uiState: SettingsUiState, languageTag: String = "es-ES") {
        composeTestRule.setLocalizedContent(languageTag) {
            AppTheme {
                SettingsScreen(uiState = uiState, onAction = {})
            }
        }
    }

    private fun loaded(
        activeTargetLocale: LanguageTag = LanguageTag("pt-PT"),
        availableTargetLocales: List<LanguageTag> = listOf(LanguageTag("pt-PT")),
        cefrLevel: CefrLevel = CefrLevel.A1,
        batchSizeText: String = "20",
        isBatchSizeValid: Boolean = true,
    ): SettingsUiState.Loaded = SettingsUiState.Loaded(
        activeTargetLocale = activeTargetLocale,
        availableTargetLocales = availableTargetLocales,
        cefrLevel = cefrLevel,
        batchSizeText = batchSizeText,
        isBatchSizeValid = isBatchSizeValid,
    )

    /**
     * Color de fondo pintado de la tarjeta con [tag]: muestrea un píxel centrado horizontalmente y
     * cerca del borde superior (4dp), por encima del `Modifier.padding(AppTheme.spacing.l)` de su
     * contenido, para no caer sobre ningún hijo ni sobre la curva de la esquina redondeada.
     */
    private fun cardBackgroundColor(tag: String): Color {
        val node = composeTestRule.onNodeWithTag(tag).performScrollTo()
        val bounds = node.getUnclippedBoundsInRoot()
        val widthPx = ((bounds.right - bounds.left).value * composeTestRule.density.density).toInt()
        val insetPx = (CARD_BACKGROUND_SAMPLE_INSET_DP * composeTestRule.density.density).toInt()
        val pixelMap = node.captureToImage().toPixelMap()
        return pixelMap[widthPx / 2, insetPx]
    }

    /**
     * Compara [actual] con [expected] admitiendo el margen de antialiasing entre emuladores
     * ([COLOR_CHANNEL_TOLERANCE] por canal), en vez de igualdad exacta. Misma técnica que
     * `PracticeSessionScreenTest.assertSolidColor` (`:feature:session`).
     */
    private fun assertSolidColor(expected: Color, actual: Color) {
        val close = abs(expected.red - actual.red) <= COLOR_CHANNEL_TOLERANCE &&
            abs(expected.green - actual.green) <= COLOR_CHANNEL_TOLERANCE &&
            abs(expected.blue - actual.blue) <= COLOR_CHANNEL_TOLERANCE
        assertTrue("expected=$expected, actual=$actual", close)
    }

    private companion object {
        // Margen para redondeos de píxeles al comparar límites de layout entre nodos (design D1,
        // fix-ui-pass-three).
        const val BOUNDS_TOLERANCE = 0.5f

        // Igual que `PracticeSessionScreenTest.COLOR_CHANNEL_TOLERANCE` (`:feature:session`).
        const val COLOR_CHANNEL_TOLERANCE = 0.08f

        // Distancia desde el borde superior de una tarjeta usada para muestrear su fondo, por debajo
        // del `Modifier.padding(AppTheme.spacing.l)` (24dp) de su contenido.
        const val CARD_BACKGROUND_SAMPLE_INSET_DP = 4f
    }
}
