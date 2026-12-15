package com.dalmuina.fraseafrase.core.designsystem.component

/**
 * Opción propia del design system para [DsLanguageOptions]: código corto y nombre a mostrar. No
 * es el tipo `LanguageTag` del dominio (ADR-0010): la feature que llama pasa el código como `String`
 * (igual que [DsLanguageBadge] recibe `languageCode: String`).
 */
data class DsLanguageOption(val code: String, val displayName: String)

/**
 * Opción de un idioma a partir de su código BCP-47, con su nombre nativo y la variante entre
 * paréntesis, que no se traduce (`interface-localization`). Un código no reconocido usa el propio
 * código como nombre, para no perder la opción.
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
