package com.dalmuina.fraseafrase.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime

/** UI tests of the study reminder card of [SettingsScreen]: switch, time, picker and blocked warning. */
class SettingsReminderCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Scenario: Recordatorio desactivado (spec: settings-screen)
    @Test
    fun givenADisabledReminder_whenShowingTheScreen_thenTheSwitchIsOffAndThereIsNoTime() {
        // Given/When: el recordatorio desactivado
        setScreen(loaded())

        // Then: la tarjeta aparece con el interruptor desactivado y sin hora
        composeTestRule.onNodeWithTag("settings-reminder-card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings-reminder-switch").assertIsOff()
        composeTestRule.onAllNodesWithTag("settings-reminder-time").assertCountEquals(0)
    }

    // Scenario: Activar muestra la hora (spec: settings-screen)
    @Test
    fun givenADisabledReminder_whenTurningItsSwitchOn_thenTheTimeIsShown() {
        // Given: el recordatorio desactivado, nunca configurado, y el formato de 24 horas
        val actions = setStatefulScreen(loaded())

        // When: el usuario activa el interruptor
        composeTestRule.onNodeWithTag("settings-reminder-switch").performScrollTo().performClick()

        // Then: se pide activar y la tarjeta muestra las 20:00
        assertEquals(listOf<SettingsAction>(SettingsAction.ToggleReminder(true)), actions)
        composeTestRule.onNodeWithTag("settings-reminder-switch").assertIsOn()
        composeTestRule.onNodeWithTag("settings-reminder-time").assertTextContains("20:00")
    }

    // Scenario: Formato de 12 horas (spec: settings-screen)
    @Test
    fun givenTwelveHourFormat_whenShowingTheScreen_thenTheTimeUsesIt() {
        // Given/When: la interfaz en inglés, formato de 12 horas y recordatorio activado a las 20:00
        composeTestRule.setLocalizedContent("en-US") {
            AppTheme {
                SettingsScreen(uiState = loaded(reminderAt(20, 0)), onAction = {}, is24Hour = false)
            }
        }

        // Then: la hora contiene "8:00" y no "20:00"
        val time = composeTestRule.onNodeWithTag("settings-reminder-time")
        time.assertTextContains("8:00", substring = true)
        time.assert(!hasText("20:00", substring = true))
    }

    // Scenario: La tarjeta va encima de las filas de navegación (spec: settings-screen)
    @Test
    fun givenRegisteredPacks_whenShowingTheScreen_thenTheReminderCardIsAboveThePackStoreRow() {
        // Given/When: el registro con un paquete
        setScreen(loaded().copy(showPackStore = true))

        // Then: la tarjeta queda encima de la fila de paquetes
        val card = composeTestRule.onNodeWithTag("settings-reminder-card").getUnclippedBoundsInRoot()
        val store = composeTestRule.onNodeWithTag("settings-pack-store").getUnclippedBoundsInRoot()
        assertTrue("card=$card, store=$store", card.bottom.value <= store.top.value + BOUNDS_TOLERANCE)
    }

    // Scenario: Aceptar una hora nueva (spec: settings-screen)
    @Test
    fun givenThePickerOpen_whenChoosingANewTimeAndAccepting_thenItIsShown() {
        // Given: el recordatorio a las 20:00 y el selector abierto
        val actions = setStatefulScreen(loaded(reminderAt(20, 0)))
        openPickerAndChoose0730()

        // When: el usuario acepta
        composeTestRule.onNodeWithText(dialogText(R.string.settings_reminder_accept)).performClick()

        // Then: la tarjeta muestra 07:30, se pide guardar esa hora y el selector se cierra
        assertEquals(listOf<SettingsAction>(SettingsAction.ChangeReminderTime(LocalTime.of(7, 30))), actions)
        composeTestRule.onNodeWithTag("settings-reminder-time").assertTextContains("07:30")
        composeTestRule.onAllNodesWithText(dialogText(R.string.settings_reminder_accept)).assertCountEquals(0)
    }

    // Scenario: Cancelar (spec: settings-screen)
    @Test
    fun givenThePickerOpen_whenChoosingANewTimeAndCancelling_thenNothingChanges() {
        // Given: el recordatorio a las 20:00 y el selector abierto
        val actions = setStatefulScreen(loaded(reminderAt(20, 0)))
        openPickerAndChoose0730()

        // When: el usuario cancela
        composeTestRule.onNodeWithText(dialogText(R.string.settings_reminder_cancel)).performClick()

        // Then: la tarjeta sigue mostrando 20:00, sin nada que guardar, y el selector se cierra
        assertEquals(emptyList<SettingsAction>(), actions)
        composeTestRule.onNodeWithTag("settings-reminder-time").assertTextContains("20:00")
        composeTestRule.onAllNodesWithText(dialogText(R.string.settings_reminder_cancel)).assertCountEquals(0)
    }

    // Scenario: Notificaciones bloqueadas (spec: settings-screen)
    @Test
    fun givenBlockedNotifications_whenShowingTheScreen_thenTheWarningIsShown() {
        // Given/When: el recordatorio activado y las notificaciones bloqueadas
        setScreen(loaded(reminderAt(20, 0), notificationsBlocked = true))

        // Then: la tarjeta muestra el aviso
        composeTestRule.onNodeWithTag("settings-reminder-blocked").performScrollTo().assertIsDisplayed()
    }

    // Scenario: Recordatorio desactivado sin aviso (spec: settings-screen)
    @Test
    fun givenADisabledReminder_whenShowingTheScreen_thenThereIsNoWarning() {
        // Given/When: el recordatorio desactivado
        setScreen(loaded())

        // Then: la tarjeta está, sin aviso
        composeTestRule.onNodeWithTag("settings-reminder-card").assertExists()
        composeTestRule.onAllNodesWithTag("settings-reminder-blocked").assertCountEquals(0)
    }

    // Scenario: Abrir los ajustes del sistema (spec: settings-screen)
    @Test
    fun givenTheWarning_whenTappingItsButton_thenOpeningTheSystemSettingsIsRequestedOnce() {
        // Given: la tarjeta con el aviso
        var openRequests = 0
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = loaded(reminderAt(20, 0), notificationsBlocked = true),
                    onAction = {},
                    onOpenNotificationSettings = { openRequests++ },
                )
            }
        }

        // When: el usuario toca su botón
        composeTestRule.onNodeWithTag("settings-reminder-open-system").performScrollTo().performClick()

        // Then: se pide abrir los ajustes una sola vez
        assertEquals(1, openRequests)
    }

    private fun openPickerAndChoose0730() {
        composeTestRule.onNodeWithTag("settings-reminder-time").performScrollTo().performClick()
        composeTestRule.onNode(dialNumber(7)).performClick()
        // The minute field, which still shows "00", switches the dial to minutes.
        composeTestRule.onNodeWithText("00").performClick()
        composeTestRule.onNode(dialNumber(30)).performClick()
    }

    // The picker dialog is its own window, which keeps the device language instead of the overridden one: its
    // texts are read from the device resources and the dial numbers are matched by their value alone.
    private fun dialogText(id: Int): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun dialNumber(value: Int) = SemanticsMatcher("dial number $value") { node ->
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("$value ") } == true
    }

    /** Screen that applies the reminder actions to its own state, as the ViewModel would. */
    private fun setStatefulScreen(initial: SettingsUiState.Loaded): List<SettingsAction> {
        val actions = mutableListOf<SettingsAction>()
        var uiState by mutableStateOf(initial)
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(
                    uiState = uiState,
                    onAction = { action ->
                        actions += action
                        val reminder = uiState.reminder
                        uiState = when (action) {
                            is SettingsAction.ToggleReminder ->
                                uiState.copy(reminder = reminder.copy(enabled = action.enabled))
                            is SettingsAction.ChangeReminderTime ->
                                uiState.copy(reminder = reminder.copy(time = action.time))
                            else -> uiState
                        }
                    },
                )
            }
        }
        return actions
    }

    private fun reminderAt(hour: Int, minute: Int) = StudyReminder(enabled = true, time = LocalTime.of(hour, minute))

    private fun setScreen(uiState: SettingsUiState) {
        composeTestRule.setLocalizedContent {
            AppTheme {
                SettingsScreen(uiState = uiState, onAction = {})
            }
        }
    }

    private fun loaded(
        reminder: StudyReminder = StudyReminder.DEFAULT,
        notificationsBlocked: Boolean = false,
    ): SettingsUiState.Loaded = SettingsUiState.Loaded(
        activeTargetLocale = LanguageTag("pt-PT"),
        availableTargetLocales = listOf(LanguageTag("pt-PT")),
        cefrLevel = CefrLevel.A1,
        batchSizeText = "20",
        isBatchSizeValid = true,
        reminder = reminder,
        notificationsBlocked = notificationsBlocked,
    )

    private companion object {
        // Rounding margin when comparing layout bounds between nodes.
        const val BOUNDS_TOLERANCE = 0.5f
    }
}
