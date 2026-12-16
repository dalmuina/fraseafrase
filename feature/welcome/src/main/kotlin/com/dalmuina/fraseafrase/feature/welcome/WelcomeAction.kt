package com.dalmuina.fraseafrase.feature.welcome

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag

sealed interface WelcomeAction {
    data object Next : WelcomeAction
    data object Skip : WelcomeAction
    data object Back : WelcomeAction
    data class SelectLanguage(val targetLocale: LanguageTag) : WelcomeAction
    data class SelectCefrLevel(val level: CefrLevel) : WelcomeAction
    data object Start : WelcomeAction
}
