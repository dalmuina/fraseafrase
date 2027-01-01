package com.dalmuina.fraseafrase.core.domain.welcome

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SelectActiveLanguage
import com.dalmuina.fraseafrase.core.domain.settings.SelectLanguageResult
import javax.inject.Inject

class CompleteWelcome @Inject constructor(
    private val selectActiveLanguage: SelectActiveLanguage,
    private val obtainUserSettings: ObtainUserSettings,
    private val saveUserSettings: SaveUserSettings,
    private val welcomeRepository: WelcomeRepository,
) {

    suspend operator fun invoke(targetLocale: LanguageTag, cefrLevel: CefrLevel): SelectLanguageResult =
        selectActiveLanguage(targetLocale).also { result ->
            if (result == SelectLanguageResult.Selected) {
                saveUserSettings(targetLocale, obtainUserSettings(targetLocale).copy(cefrLevel = cefrLevel))
                welcomeRepository.markCompleted()
            }
        }
}
