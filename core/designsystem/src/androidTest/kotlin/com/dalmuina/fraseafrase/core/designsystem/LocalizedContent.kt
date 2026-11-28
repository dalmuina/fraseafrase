package com.dalmuina.fraseafrase.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.Locales
import androidx.compose.ui.text.intl.LocaleList

/**
 * Pins the interface language of [content], so tests that assert texts do not depend on the device
 * language (localize-interface, design D6).
 */
@Composable
internal fun LocalizedContent(languageTag: String = "es-ES", content: @Composable () -> Unit) {
    DeviceConfigurationOverride(
        override = DeviceConfigurationOverride.Locales(LocaleList(languageTag)),
        content = content
    )
}
