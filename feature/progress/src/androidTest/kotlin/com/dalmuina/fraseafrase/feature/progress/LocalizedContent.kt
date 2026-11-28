package com.dalmuina.fraseafrase.feature.progress

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.intl.LocaleList

/**
 * Sets [content] with the interface language pinned to [languageTag], so tests that assert texts do not
 * depend on the device language (localize-interface, design D6).
 */
internal fun ComposeContentTestRule.setLocalizedContent(
    languageTag: String = "es-ES",
    content: @Composable () -> Unit,
) {
    setContent {
        DeviceConfigurationOverride(
            override = DeviceConfigurationOverride.Locales(LocaleList(languageTag)),
            content = content,
        )
    }
}
