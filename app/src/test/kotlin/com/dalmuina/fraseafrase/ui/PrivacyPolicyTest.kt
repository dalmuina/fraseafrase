package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.platform.UriHandler
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PrivacyPolicyTest {

    private class FakeUriHandler(private val failure: Throwable? = null) : UriHandler {
        val opened = mutableListOf<String>()

        override fun openUri(uri: String) {
            opened += uri
            failure?.let { throw it }
        }
    }

    // Scenario: Tocar la fila abre la política (spec: settings-screen)
    @Test
    fun `given a uri handler when opening the privacy policy then the exact url is opened once`() {
        val handler = FakeUriHandler()

        handler.openPrivacyPolicy()

        handler.opened shouldBe listOf("https://dalmuina.github.io/fraseafrase-web/privacy/")
    }

    // Scenario: Ninguna app puede abrir la política (spec: settings-screen)
    @Test
    fun `given no app able to open it when opening the privacy policy then nothing is propagated`() {
        val handler = FakeUriHandler(IllegalArgumentException("No activity found"))

        handler.openPrivacyPolicy()

        handler.opened.size shouldBe 1
    }
}
