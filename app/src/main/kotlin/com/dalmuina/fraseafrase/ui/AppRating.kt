package com.dalmuina.fraseafrase.ui

import androidx.compose.ui.platform.UriHandler

// Always the production id: `debug` builds carry the `.debug` suffix and have no listing (add-rate-app-link design D2).
internal const val APP_RATING_URL = "https://play.google.com/store/apps/details?id=com.dalmuina.fraseafrase"

/** Asks the device to open the Google Play listing so the user can rate the app. */
internal fun UriHandler.openAppRating() = openUriOrIgnore(APP_RATING_URL)
