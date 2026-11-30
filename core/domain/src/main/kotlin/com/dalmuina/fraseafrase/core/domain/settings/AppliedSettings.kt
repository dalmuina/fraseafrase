package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource

/** Los ajustes y las fuentes con los que se compuso la tanda activa de un idioma destino. */
data class AppliedSettings(val settings: UserSettings, val sources: Set<PhraseSource>)
