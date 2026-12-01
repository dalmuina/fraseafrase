package com.dalmuina.fraseafrase.core.domain.settings

import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource

/** The settings and sources the active batch of a target language was composed with. */
data class AppliedSettings(val settings: UserSettings, val sources: Set<PhraseSource>)
