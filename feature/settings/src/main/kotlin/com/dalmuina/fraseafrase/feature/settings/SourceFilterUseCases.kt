package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.settings.ObtainSourceFilter
import com.dalmuina.fraseafrase.core.domain.settings.SetSourceActive
import javax.inject.Inject

/** Casos de uso del filtro de fuentes que usa la pantalla de ajustes: leer las opciones y cambiar una. */
class SourceFilterUseCases @Inject constructor(
    val obtainOptions: ObtainSourceFilter,
    val setActive: SetSourceActive,
)
