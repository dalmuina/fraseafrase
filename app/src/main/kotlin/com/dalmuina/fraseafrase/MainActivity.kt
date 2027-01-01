package com.dalmuina.fraseafrase

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.reminder.ScheduleReminderOnStart
import com.dalmuina.fraseafrase.ui.FraseAFraseRoot
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var refreshEntitlementsOnStart: RefreshEntitlementsOnStart

    @Inject
    lateinit var scheduleReminderOnStart: ScheduleReminderOnStart

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withTranslatedLocale())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Drops the splash window background declared for this activity in the manifest.
        setTheme(R.style.Theme_FraseAFrase)
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(refreshEntitlementsOnStart)
        lifecycle.addObserver(scheduleReminderOnStart)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                FraseAFraseRoot()
            }
        }
    }
}
