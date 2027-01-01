package com.dalmuina.fraseafrase.core.data.purchases

import com.android.billingclient.api.BillingClient.BillingResponseCode
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BillingResponseTest {

    // Spec pack-purchases: "Compra completada con Play", the successful response
    @Test
    fun `given the ok code when translating then the response is ok`() {
        billingResponseOf(BillingResponseCode.OK) shouldBe BillingResponse.Ok
    }

    // Spec pack-purchases: "Compra cancelada en Play"
    @Test
    fun `given the user canceled code when translating then the response is user canceled`() {
        billingResponseOf(BillingResponseCode.USER_CANCELED) shouldBe BillingResponse.UserCanceled
    }

    // Spec pack-purchases: "Producto ya poseído en Play"
    @Test
    fun `given the item already owned code when translating then the response is already owned`() {
        billingResponseOf(BillingResponseCode.ITEM_ALREADY_OWNED) shouldBe BillingResponse.ItemAlreadyOwned
    }

    // Spec pack-purchases: "Oferta con Play no disponible"
    @Test
    fun `given a code meaning play cannot be reached when translating then the response is unavailable`() {
        // Given
        val codes = listOf(
            BillingResponseCode.BILLING_UNAVAILABLE,
            BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.SERVICE_DISCONNECTED,
            BillingResponseCode.FEATURE_NOT_SUPPORTED,
            BillingResponseCode.NETWORK_ERROR,
        )

        // When
        val responses = codes.map(::billingResponseOf)

        // Then
        responses shouldBe codes.map { BillingResponse.Unavailable }
    }

    // Spec pack-purchases: "Error de Play al comprar"
    @Test
    fun `given any other code when translating then the response is error`() {
        // Given
        val codes = listOf(
            BillingResponseCode.ERROR,
            BillingResponseCode.DEVELOPER_ERROR,
            BillingResponseCode.ITEM_UNAVAILABLE,
        )

        // When
        val responses = codes.map(::billingResponseOf)

        // Then
        responses shouldBe codes.map { BillingResponse.Error }
    }
}
