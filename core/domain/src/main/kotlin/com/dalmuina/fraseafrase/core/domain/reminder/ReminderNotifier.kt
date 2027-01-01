package com.dalmuina.fraseafrase.core.domain.reminder

import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag

/** Port of the reminder notification. */
interface ReminderNotifier {

    /** False when the notifications of the app or of its channel are blocked. */
    fun canNotify(): Boolean

    fun notify(targetLocale: LanguageTag)
}
