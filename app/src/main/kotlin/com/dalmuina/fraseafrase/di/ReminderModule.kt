package com.dalmuina.fraseafrase.di

import android.content.Context
import com.dalmuina.fraseafrase.core.data.reminder.DataStoreStudyReminderDataSource
import com.dalmuina.fraseafrase.core.domain.reminder.PracticeDayRepository
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderNotifier
import com.dalmuina.fraseafrase.core.domain.reminder.ReminderScheduler
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository
import com.dalmuina.fraseafrase.core.domain.time.Clock
import com.dalmuina.fraseafrase.core.platform.reminder.AlarmReminderScheduler
import com.dalmuina.fraseafrase.core.platform.reminder.LocalizedContext
import com.dalmuina.fraseafrase.core.platform.reminder.NotificationReminderNotifier
import com.dalmuina.fraseafrase.core.platform.time.SystemClock
import com.dalmuina.fraseafrase.withTranslatedLocale
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** Bindings of the study reminder, apart from [PersistenceModule] so instrumented tests can replace them. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {

    @Binds
    abstract fun bindStudyReminderRepository(source: DataStoreStudyReminderDataSource): StudyReminderRepository

    @Binds
    abstract fun bindPracticeDayRepository(source: DataStoreStudyReminderDataSource): PracticeDayRepository

    @Binds
    abstract fun bindReminderScheduler(scheduler: AlarmReminderScheduler): ReminderScheduler

    @Binds
    abstract fun bindReminderNotifier(notifier: NotificationReminderNotifier): ReminderNotifier

    @Binds
    abstract fun bindClock(clock: SystemClock): Clock

    companion object {

        // Evaluated on every use: the interface language can change while the process lives.
        @Provides
        fun provideLocalizedContext(@ApplicationContext context: Context): LocalizedContext =
            LocalizedContext { context.withTranslatedLocale() }
    }
}
