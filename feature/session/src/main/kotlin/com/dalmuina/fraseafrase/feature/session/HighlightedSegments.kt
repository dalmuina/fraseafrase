package com.dalmuina.fraseafrase.feature.session

import com.dalmuina.fraseafrase.core.designsystem.component.DsInfoBannerSegment

/**
 * Splits the already formatted [text] into banner segments, emphasizing every occurrence of each of the
 * [highlights] wherever the translation places it (design D4 of `localize-interface`). Matching is exact,
 * case-sensitive and without overlaps (the longest fragment wins); missing fragments are ignored.
 */
internal fun highlightedSegments(text: String, highlights: List<String>): List<DsInfoBannerSegment> {
    val fragments = highlights.filter { it.isNotEmpty() }.sortedByDescending { it.length }
    val segments = mutableListOf<DsInfoBannerSegment>()
    var plainStart = 0
    var index = 0
    while (index < text.length) {
        val match = fragments.firstOrNull { text.startsWith(it, startIndex = index) }
        if (match == null) {
            index++
        } else {
            if (plainStart < index) segments += DsInfoBannerSegment(text = text.substring(plainStart, index))
            segments += DsInfoBannerSegment(text = match, emphasized = true)
            index += match.length
            plainStart = index
        }
    }
    if (plainStart < text.length) segments += DsInfoBannerSegment(text = text.substring(plainStart))
    return segments
}
