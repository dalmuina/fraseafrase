package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.platform.UriHandler

internal const val PRIVACY_POLICY_URL = "https://dalmuina.github.io/fraseafrase-web/privacy/"

/** Asks the device to open the privacy policy (add-privacy-policy-link design D2). */
internal fun UriHandler.openPrivacyPolicy() = openUriOrIgnore(PRIVACY_POLICY_URL)
