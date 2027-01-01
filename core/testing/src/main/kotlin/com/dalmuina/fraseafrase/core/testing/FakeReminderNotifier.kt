package com.dalmuina.fraseafrase.core.testing

import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderNotifier

/** Fake of [ReminderNotifier] that records the target language of every notification shown. */
class FakeReminderNotifier(var allowed: Boolean = true) : ReminderNotifier {

    private val shown = mutableListOf<LanguageTag>()

    val notifications: List<LanguageTag> get() = shown

    override fun canNotify(): Boolean = allowed

    override fun notify(targetLocale: LanguageTag) {
        shown += targetLocale
    }
}
