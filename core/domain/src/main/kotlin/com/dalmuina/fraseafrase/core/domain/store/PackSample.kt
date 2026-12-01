package com.dalmuina.fraseafrase.core.domain.store

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel

/** Preview phrase of a pack: its level and its texts in the target and source languages. */
data class PackSample(val level: CefrLevel, val target: String, val source: String)
