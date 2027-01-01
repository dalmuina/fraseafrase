package com.dalmuina.fraseafrase.core.platform.reminder

import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import java.util.Locale

/** Name of the language written in that same language, capitalised as it heads a title. */
fun nativeLanguageName(tag: LanguageTag): String {
    val locale = Locale.forLanguageTag(tag.value)
    return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
}
