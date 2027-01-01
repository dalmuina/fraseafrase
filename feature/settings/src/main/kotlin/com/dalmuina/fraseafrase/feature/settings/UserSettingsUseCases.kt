package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.reminder.ObtainStudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.SaveStudyReminder
import com.dalmuina.fraseafrase.core.domain.settings.ObtainUserSettings
import com.dalmuina.fraseafrase.core.domain.settings.SaveUserSettings
import javax.inject.Inject

/** Use cases that read and save the user's choices: per target language settings and the study reminder. */
class UserSettingsUseCases @Inject constructor(
    val obtain: ObtainUserSettings,
    val save: SaveUserSettings,
    val obtainReminder: ObtainStudyReminder,
    val saveReminder: SaveStudyReminder,
)
