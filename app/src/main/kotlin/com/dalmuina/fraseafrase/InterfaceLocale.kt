package com.dalmuina.fraseafrase

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

// Language subtags with their own resources; must match `localeFilters` in app/build.gradle.kts.
private val TranslatedLanguages = setOf("es", "pt", "en", "fr", "de", "it", "ru")

// Language of the default resources (`values/`).
private const val DEFAULT_LANGUAGE_TAG = "en-GB"

/** Language the configuration must be forced to, or null when the device already has a translated one. */
internal fun forcedLanguageTag(languageTags: List<String>): String? =
    DEFAULT_LANGUAGE_TAG.takeIf { languageTags.none { Locale.forLanguageTag(it).language in TranslatedLanguages } }

/** Override that changes only the locale and layout direction, keeping the rest of the device settings. */
internal fun languageOverrideConfiguration(languageTag: String): Configuration =
    Configuration().apply {
        // A new Configuration has fontScale = 1, which would override the device value; 0 means undefined.
        fontScale = 0f
        setLocale(Locale.forLanguageTag(languageTag))
    }

/**
 * Android picks plural categories from the configuration locale, not from the resolved resources. Without any
 * translated language, texts come from `values/`, so the configuration must be English too (design D8).
 * `LocaleList.getDefault()` is left untouched: the domain still sees the real device languages (ADR-0032).
 */
internal fun Context.withTranslatedLocale(): Context {
    val locales = resources.configuration.locales
    val languageTags = List(locales.size()) { locales[it].toLanguageTag() }
    val forced = forcedLanguageTag(languageTags) ?: return this
    return createConfigurationContext(languageOverrideConfiguration(forced))
}
