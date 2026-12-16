package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import com.dalmuina.fraseafrase.InMemoryWelcomeRepository
import com.dalmuina.fraseafrase.MainActivity
import com.dalmuina.fraseafrase.core.data.purchases.SimulatedPurchaseControls
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.welcome.WelcomeRepository
import com.dalmuina.fraseafrase.di.WelcomeModule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject
import com.dalmuina.fraseafrase.feature.store.R as StoreR

/**
 * Navigation between Settings and the pack store (specs `pack-store` and `settings-screen`), on the real debug graph:
 * the tests use the `travel` pack (its row, checkbox and samples) and purchases are simulated. They do not depend
 * on how many packs the registry holds.
 */
@UninstallModules(WelcomeModule::class)
@HiltAndroidTest
class StoreNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // The welcome is already completed: these tests start on the main screens.
    @BindValue
    @JvmField
    val welcomeRepository: WelcomeRepository = InMemoryWelcomeRepository(completed = true)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var controls: SimulatedPurchaseControls

    @Inject
    lateinit var entitlementRepository: EntitlementRepository

    // The simulated system keeps its state between runs: the travel pack must be for sale again.
    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking {
            controls.setPurchasesAvailable(true)
            controls.refund(PackId("travel"))
            entitlementRepository.refresh()
        }
    }

    // Scenario: Abrir la tienda desde Ajustes (spec: pack-store)
    // Scenario: Tocar la fila abre la tienda (spec: settings-screen)
    @Test
    fun givenSettingsScreen_whenTappingThePackStoreRow_thenTheStoreIsShownWithTheBottomBar() {
        openSettings()

        openStore()

        composeTestRule.onNodeWithTag(PACK_TAG).assertExists()
        composeTestRule.onNodeWithTag(NAV_TAG_PRACTICE).assertExists()
        composeTestRule.onNodeWithTag(NAV_TAG_PROGRESS).assertExists()
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).assertIsSelected()
    }

    // Scenario: Volver con el botón de la barra superior (spec: pack-store)
    @Test
    fun givenOpenStore_whenTappingTheTopBarBackButton_thenSettingsIsShown() {
        openSettings()
        openStore()

        composeTestRule.onNodeWithTag(STORE_BACK_TAG).performClick()

        waitForTag(SETTINGS_ROW_TAG)
        composeTestRule.onNodeWithTag(STORE_BACK_TAG).assertDoesNotExist()
    }

    // Scenario: Volver con el botón atrás del sistema (spec: pack-store)
    @Test
    fun givenOpenStore_whenPressingSystemBack_thenSettingsIsShownAndTheAppStaysOpen() {
        openSettings()
        openStore()

        Espresso.pressBack()

        waitForTag(SETTINGS_ROW_TAG)
        composeTestRule.onNodeWithTag(STORE_BACK_TAG).assertDoesNotExist()
        assertFalse(composeTestRule.activity.isFinishing)
    }

    // Scenario: Elegir otra pestaña cierra la tienda (spec: pack-store)
    @Test
    fun givenOpenStore_whenSelectingPracticeAndThenSettings_thenSettingsIsShownInsteadOfTheStore() {
        openSettings()
        openStore()

        composeTestRule.onNodeWithTag(NAV_TAG_PRACTICE).performClick()
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).performClick()

        waitForTag(SETTINGS_ROW_TAG)
        composeTestRule.onNodeWithTag(STORE_BACK_TAG).assertDoesNotExist()
    }

    // Scenario: Reabrir la tienda empieza de cero (spec: pack-store)
    @Test
    fun givenExpandedAndSelectedPack_whenReopeningTheStore_thenSamplesAreFoldedAndNothingIsSelected() {
        openSettings()
        openStore()
        waitForTag(CHECKBOX_TAG)
        composeTestRule.onNodeWithTag(SAMPLES_TOGGLE_TAG).performScrollTo().performClick()
        composeTestRule.onNodeWithTag(CHECKBOX_TAG).performScrollTo().performClick()
        composeTestRule.onNodeWithTag(CHECKBOX_TAG).assertIsOn()
        composeTestRule.onNodeWithTag(SAMPLES_TOGGLE_TAG)
            .assertTextEquals(composeTestRule.activity.getString(StoreR.string.store_samples_hide))

        composeTestRule.onNodeWithTag(STORE_BACK_TAG).performClick()
        waitForTag(SETTINGS_ROW_TAG)
        openStore()
        waitForTag(CHECKBOX_TAG)

        composeTestRule.onNodeWithTag(CHECKBOX_TAG).assertIsOff()
        composeTestRule.onNodeWithTag(SAMPLES_TOGGLE_TAG)
            .assertTextEquals(composeTestRule.activity.getString(StoreR.string.store_samples_show))
    }

    // Scenario: La tienda sigue abierta tras recrear la actividad (spec: pack-store)
    @Test
    fun givenOpenStore_whenRecreatingTheActivity_thenTheStoreIsStillShownWithSettingsSelected() {
        openSettings()
        openStore()

        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitForIdle()

        waitForTag(PACK_TAG)
        composeTestRule.onNodeWithTag(STORE_BACK_TAG).assertExists()
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).assertIsSelected()
    }

    // Scenario: Atrás cierra la tienda tras recrear la actividad (spec: pack-store)
    @Test
    fun givenOpenStoreAndRecreatedActivity_whenPressingSystemBack_thenSettingsIsShown() {
        openSettings()
        openStore()
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitForIdle()
        waitForTag(PACK_TAG)

        val recreatedActivity = composeTestRule.activity
        composeTestRule.runOnIdle {
            assertTrue(recreatedActivity.onBackPressedDispatcher.hasEnabledCallbacks())
        }
        Espresso.pressBack()

        waitForTag(SETTINGS_ROW_TAG)
        composeTestRule.onNodeWithTag(STORE_BACK_TAG).assertDoesNotExist()
        assertFalse(composeTestRule.activity.isFinishing)
    }

    private fun openSettings() {
        composeTestRule.onNodeWithTag(NAV_TAG_SETTINGS).performClick()
        waitForTag(SETTINGS_ROW_TAG)
    }

    private fun openStore() {
        composeTestRule.onNodeWithTag(SETTINGS_ROW_TAG).performScrollTo().performClick()
        waitForTag(PACK_TAG)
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
        const val SETTINGS_ROW_TAG = "settings-pack-store"
        const val STORE_BACK_TAG = "store-back"
        const val PACK_TAG = "store-pack-travel"
        const val CHECKBOX_TAG = "store-pack-travel-checkbox"
        const val SAMPLES_TOGGLE_TAG = "store-pack-travel-samples-toggle"
        const val WAIT_TIMEOUT_MILLIS = 10_000L
    }
}
