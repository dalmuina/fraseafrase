package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.platform.UriHandler

internal const val PRIVACY_POLICY_URL = "https://dalmuina.github.io/fraseafrase-web/privacy/"

/**
 * Asks the device to open the privacy policy. `AndroidUriHandler` turns a missing browser into an
 * [IllegalArgumentException]; the only effect then is to do nothing (add-privacy-policy-link design D2).
 */
internal fun UriHandler.openPrivacyPolicy() {
    try {
        openUri(PRIVACY_POLICY_URL)
    } catch (_: IllegalArgumentException) {
        // No app can open the page: stay on the settings screen.
    }
}
