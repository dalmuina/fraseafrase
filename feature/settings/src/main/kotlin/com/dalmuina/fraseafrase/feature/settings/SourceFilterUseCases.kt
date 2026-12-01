package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.settings.ObtainSourceFilter
import com.dalmuina.fraseafrase.core.domain.settings.SetSourceActive
import javax.inject.Inject

/** Source filter use cases of the settings screen: reading the options and changing one. */
class SourceFilterUseCases @Inject constructor(
    val obtainOptions: ObtainSourceFilter,
    val setActive: SetSourceActive,
)
