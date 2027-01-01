package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.settings.ObtainSourceFilter
import com.dalmuina.fraseafrase.core.domain.settings.SetSourceActive
import com.dalmuina.fraseafrase.core.domain.store.HasRegisteredPacks
import javax.inject.Inject

/**
 * Source and pack use cases of the settings screen: reading the filter options, changing one and knowing whether
 * there is any registered pack to offer in the store.
 */
class SourceFilterUseCases @Inject constructor(
    val obtainOptions: ObtainSourceFilter,
    val setActive: SetSourceActive,
    val hasRegisteredPacks: HasRegisteredPacks,
)
