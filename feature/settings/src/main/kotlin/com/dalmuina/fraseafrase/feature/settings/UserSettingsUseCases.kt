package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import javax.inject.Inject

/** Casos de uso de los ajustes por idioma destino que usa la pantalla de ajustes: leerlos y guardarlos. */
class UserSettingsUseCases @Inject constructor(
    val obtain: ObtainUserSettings,
    val save: SaveUserSettings,
)
