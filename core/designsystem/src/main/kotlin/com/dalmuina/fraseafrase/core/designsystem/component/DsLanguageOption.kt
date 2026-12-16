package com.dalmuina.fraseafrase.core.designsystem.component

/**
 * Design system option for [DsLanguageOptions]: short code and display name. It is not the domain
 * `LanguageTag` (ADR-0010): the calling feature passes the code as a `String` (as [DsLanguageBadge]
 * receives `languageCode: String`).
 */
data class DsLanguageOption(val code: String, val displayName: String)

/**
 * Option of a language from its BCP-47 code, with its native name and the variant in parentheses, which
 * is not translated (`interface-localization`). An unknown code uses the code itself as name, so that
 * the option is not lost.
 */
fun dsLanguageOption(code: String): DsLanguageOption = DsLanguageOption(
    code = code,
    displayName = when (code) {
        "pt-PT" -> "Português (Portugal)"
        "es-ES" -> "Español (España)"
        "it-IT" -> "Italiano (Italia)"
        "en-GB" -> "English (UK)"
        "de-DE" -> "Deutsch (Deutschland)"
        "fr-FR" -> "Français (France)"
        "ru-RU" -> "Русский (Россия)"
        else -> code
    },
)
