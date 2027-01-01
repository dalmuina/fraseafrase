package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.platform.UriHandler
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AppRatingTest {

    private class FakeUriHandler(private val failure: Throwable? = null) : UriHandler {
        val opened = mutableListOf<String>()

        override fun openUri(uri: String) {
            opened += uri
            failure?.let { throw it }
        }
    }

    // Scenario: Tocar la fila abre la ficha de Google Play (spec: settings-screen)
    @Test
    fun `given a uri handler when opening the app rating then the exact listing url is opened once`() {
        val handler = FakeUriHandler()

        handler.openAppRating()

        handler.opened shouldBe listOf("https://play.google.com/store/apps/details?id=com.dalmuina.fraseafrase")
    }

    // Scenario: Ninguna app puede abrir la ficha (spec: settings-screen)
    @Test
    fun `given no app able to open it when opening the app rating then nothing is propagated`() {
        val handler = FakeUriHandler(IllegalArgumentException("No activity found"))

        handler.openAppRating()

        handler.opened.size shouldBe 1
    }
}
