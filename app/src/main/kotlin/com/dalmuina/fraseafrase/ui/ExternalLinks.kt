package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.platform.UriHandler

/**
 * Asks the device to open an external page. `AndroidUriHandler` turns a missing app able to open it into an
 * [IllegalArgumentException]; the only effect then is to do nothing (add-privacy-policy-link design D2).
 */
internal fun UriHandler.openUriOrIgnore(uri: String) {
    try {
        openUri(uri)
    } catch (_: IllegalArgumentException) {
        // No app can open the page: stay on the current screen.
    }
}
