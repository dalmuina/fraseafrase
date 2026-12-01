package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import javax.inject.Inject

/** Per target language settings use cases of the settings screen: reading and saving them. */
class UserSettingsUseCases @Inject constructor(
    val obtain: ObtainUserSettings,
    val save: SaveUserSettings,
)
