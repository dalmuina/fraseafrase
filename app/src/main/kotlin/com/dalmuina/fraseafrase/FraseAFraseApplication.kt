package com.dalmuina.fraseafrase

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FraseAFraseApplication : Application() {

    @Inject
    lateinit var foregroundActivityTracker: ForegroundActivityTracker

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(foregroundActivityTracker)
    }
}
