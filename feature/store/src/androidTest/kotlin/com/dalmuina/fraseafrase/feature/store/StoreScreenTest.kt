package com.dalmuina.fraseafrase.feature.store

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.Price
import com.dalmuina.fraseafrase.core.domain.store.PackSample
import com.dalmuina.fraseafrase.core.domain.store.StorePack
import com.dalmuina.fraseafrase.core.domain.store.StorePackStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** UI tests of the stateless [StoreScreen] (ADR-0007): every test builds the state by hand. */
class StoreScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val actions = mutableListOf<StoreAction>()
    private var backCount = 0

    // Scenario: Precio de un paquete bloqueado en español (spec: pack-store)
    @Test
    fun givenPackForSale_whenShowingTheStore_thenItHasAnUncheckedBoxAndAPrice() {
        // Given/When
        setScreen(loaded(pack("p1", forSale())))

        // Then
        composeTestRule.onNodeWithText("Pack p1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Description p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("store-pack-p1-checkbox").assertIsDisplayed().assertIsOff()
        composeTestRule.onNodeWithTag("store-pack-p1-price").assertIsDisplayed()
        assertAbsent("store-pack-p1-status")
    }

    // Scenario: Paquete comprado (spec: pack-store)
    @Test
    fun givenOwnedPack_whenShowingTheStore_thenItShowsBoughtWithIconAndNoSale() {
        // Given/When
        setScreen(loaded(pack("p1", StorePackStatus.Owned)))

        // Then
        assertStatusWithIcon("p1", "Comprado")
        assertAbsent("store-pack-p1-checkbox")
        assertAbsent("store-pack-p1-price")
    }

    // Scenario: Paquete pendiente (spec: pack-store)
    @Test
    fun givenPendingPack_whenShowingTheStore_thenItShowsPendingWithIconAndNoSale() {
        // Given/When
        setScreen(loaded(pack("p1", StorePackStatus.Pending)))

        // Then
        assertStatusWithIcon("p1", "Compra pendiente")
        assertAbsent("store-pack-p1-checkbox")
        assertAbsent("store-pack-p1-price")
    }

    // Scenario: Paquete sin oferta (spec: pack-store)
    @Test
    fun givenOnePackWithoutOffer_whenShowingTheStore_thenOnlyTheOtherCanBeBought() {
        // Given/When
        setScreen(loaded(pack("p1", forSale()), pack("p2", StorePackStatus.NotForSale)))

        // Then
        composeTestRule.onNodeWithTag("store-pack-p2-status").assertTextEquals("No disponible")
        assertAbsent("store-pack-p2-checkbox")
        assertAbsent("store-pack-p2-price")
        composeTestRule.onNodeWithTag("store-pack-p1-checkbox").assertIsDisplayed()
        composeTestRule.onNodeWithTag("store-pack-p1-price").assertIsDisplayed()
    }

    // Scenario: Desplegar las muestras (spec: pack-store)
    @Test
    fun givenFoldedSamples_whenExpandingThem_thenLevelAndBothTextsAreShown() {
        // Given: the screen applies the toggle as the view model would
        var state by mutableStateOf(loaded(pack("p1", forSale(), samples = listOf(SAMPLE))))
        composeTestRule.setLocalizedContent {
            AppTheme {
                StoreScreen(
                    uiState = state,
                    onAction = { action ->
                        actions += action
                        if (action is StoreAction.ToggleSamples) state = state.copy(expanded = setOf(action.id))
                    },
                    onBack = {},
                )
            }
        }
        composeTestRule.onAllNodesWithText(SAMPLE.target).assertCountEquals(0)

        // When
        composeTestRule.onNodeWithTag("store-pack-p1-samples-toggle").performClick()

        // Then
        assertEquals(listOf<StoreAction>(StoreAction.ToggleSamples(PackId("p1"))), actions)
        composeTestRule.onNodeWithText("B1").assertIsDisplayed()
        composeTestRule.onNodeWithText(SAMPLE.target).assertIsDisplayed()
        composeTestRule.onNodeWithText(SAMPLE.source).assertIsDisplayed()
    }

    // Scenario: Oferta sin compras disponibles (spec: pack-store)
    @Test
    fun givenPurchasesUnavailable_whenShowingTheStore_thenThereIsABannerAndNothingForSale() {
        // Given/When
        setScreen(
            loaded(pack("p1", StorePackStatus.NotForSale), pack("p2", StorePackStatus.Owned))
                .copy(
                    purchasesAvailable = false,
                    total = null,
                ),
        )

        // Then
        composeTestRule.onNodeWithTag("store-unavailable-banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pack p1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Description p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("store-pack-p2-status").assertTextEquals("Comprado")
        listOf(
            "store-pack-p1-checkbox",
            "store-pack-p1-price",
            "store-pack-p1-status",
            "store-total",
            "store-purchase",
            "store-select-all",
        ).forEach(::assertAbsent)
    }

    // Scenario: Las muestras se ven sin compras disponibles (spec: pack-store)
    @Test
    fun givenPurchasesUnavailableAndExpandedPack_whenShowingTheStore_thenEverySampleCanBeSeen() {
        // Given
        val samples = (1..10).map { PackSample(CefrLevel.A1, "target $it", "source $it") }

        // When
        setScreen(
            loaded(pack("p1", StorePackStatus.NotForSale, samples = samples))
                .copy(
                    purchasesAvailable = false,
                    total = null,
                    expanded = setOf(PackId("p1")),
                ),
        )

        // Then
        samples.forEach { sample ->
            composeTestRule.onNodeWithText(sample.target).performScrollTo().assertIsDisplayed()
        }
    }

    // Scenario: Sin selección el botón está deshabilitado (spec: pack-store)
    @Test
    fun givenEmptySelection_whenShowingTheStore_thenTheTotalIsShownAndTheButtonIsDisabled() {
        // Given/When
        setScreen(loaded(pack("p1", forSale())))

        // Then
        composeTestRule.onNodeWithTag("store-total").assertIsDisplayed()
        composeTestRule.onNodeWithTag("store-purchase").assertIsNotEnabled()
        assertAbsent("store-nothing-for-sale")
        assertAbsent("store-unavailable-banner")
    }

    // Scenario: Marcar y desmarcar un paquete (spec: pack-store)
    @Test
    fun givenSelectedPack_whenTappingItsBox_thenTheToggleIsRequested() {
        // Given
        setScreen(loaded(pack("p1", forSale())).copy(selection = setOf(PackId("p1"))))

        // When
        composeTestRule.onNodeWithTag("store-pack-p1-checkbox").assertIsOn().performClick()

        // Then
        assertEquals(listOf<StoreAction>(StoreAction.ToggleSelection(PackId("p1"))), actions)
    }

    // Scenarios: Seleccionar todo; Comprar dos paquetes en una compra (spec: pack-store)
    @Test
    fun givenASelection_whenTappingSelectAllAndPurchase_thenBothActionsAreRequested() {
        // Given
        setScreen(loaded(pack("p1", forSale())).copy(selection = setOf(PackId("p1"))))

        // When
        composeTestRule.onNodeWithTag("store-select-all").performClick()
        composeTestRule.onNodeWithTag("store-purchase").assertIsEnabled().performClick()

        // Then
        assertEquals(listOf(StoreAction.SelectAllLocked, StoreAction.Purchase), actions)
    }

    // Scenario: Sin paquetes bloqueados no se ofrece la acción (spec: pack-store)
    @Test
    fun givenNothingForSale_whenShowingTheStore_thenSelectAllAndTotalAreNotShown() {
        // Given/When
        setScreen(
            loaded(pack("p1", StorePackStatus.Owned), pack("p2", StorePackStatus.Pending)).copy(total = null),
        )

        // Then
        assertAbsent("store-select-all")
        assertAbsent("store-total")
        composeTestRule.onNodeWithTag("store-purchase").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("store-nothing-for-sale")
            .assertTextEquals("Ya tienes todos los paquetes a la venta")
    }

    // Scenario: Compra en curso (spec: pack-store)
    @Test
    fun givenPurchaseInProgress_whenShowingTheStore_thenTheButtonIsDisabled() {
        // Given/When
        setScreen(loaded(pack("p1", forSale())).copy(selection = setOf(PackId("p1")), isPurchasing = true))

        // Then
        composeTestRule.onNodeWithTag("store-purchase").assertIsNotEnabled()
    }

    // Scenarios: Compra completada; El mensaje se muestra una sola vez (spec: pack-store)
    @Test
    fun givenAMessage_whenItIsDismissed_thenItIsReportedAsShown() {
        // Given
        setScreen(loaded(pack("p1", StorePackStatus.Owned)).copy(total = null, message = StoreMessage.Unlocked))
        composeTestRule.onNodeWithText("Paquetes desbloqueados").assertIsDisplayed()

        // When: the snackbar times out
        composeTestRule.mainClock.advanceTimeBy(SNACKBAR_TIMEOUT_MILLIS)

        // Then
        composeTestRule.waitUntil { actions.isNotEmpty() }
        assertEquals(listOf<StoreAction>(StoreAction.MessageShown), actions)
    }

    // Scenario: Volver con el botón de la barra superior (spec: pack-store)
    @Test
    fun givenTheStore_whenTappingTheTopBarBackButton_thenOnBackIsCalled() {
        // Given
        setScreen(loaded(pack("p1", forSale())))

        // When
        composeTestRule.onNodeWithTag("store-back").performClick()

        // Then
        assertEquals(1, backCount)
    }

    private fun setScreen(state: StoreUiState) {
        composeTestRule.setLocalizedContent {
            AppTheme {
                StoreScreen(uiState = state, onAction = { actions += it }, onBack = { backCount++ })
            }
        }
    }

    private fun assertStatusWithIcon(id: String, text: String) {
        composeTestRule.onNodeWithTag("store-pack-$id-status").assertTextEquals(text)
        composeTestRule.onNodeWithTag("store-pack-$id-status-icon", useUnmergedTree = true).assertIsDisplayed()
    }

    private fun assertAbsent(tag: String) {
        composeTestRule.onAllNodesWithTag(tag, useUnmergedTree = true).assertCountEquals(0)
    }

    private fun forSale() = StorePackStatus.ForSale(Price(amountMicros = 990_000, currencyCode = "EUR"))

    private fun pack(id: String, status: StorePackStatus, samples: List<PackSample> = emptyList()) =
        StorePack(PackId(id), "Pack $id", "Description $id", samples, status)

    /** Store with purchases available and nothing selected; each test copies what it needs to change. */
    private fun loaded(vararg packs: StorePack) = StoreUiState.Loaded(
        packs = packs.toList(),
        purchasesAvailable = true,
        total = Price(amountMicros = 0, currencyCode = "EUR"),
    )

    private companion object {
        val SAMPLE = PackSample(CefrLevel.B1, target = "Onde fica a estação?", source = "¿Dónde está la estación?")
        const val SNACKBAR_TIMEOUT_MILLIS = 15_000L
    }
}
