package com.dalmuina.fraseafrase

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.dalmuina.fraseafrase.core.data.purchases.ForegroundActivityProvider
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps a weak reference to the resumed activity so Play can show the purchase flow on it (ADR-0034). */
@Singleton
class ForegroundActivityTracker @Inject constructor() :
    Application.ActivityLifecycleCallbacks,
    ForegroundActivityProvider {

    private var foreground: WeakReference<Activity>? = null

    override fun current(): Activity? = foreground?.get()

    override fun onActivityResumed(activity: Activity) {
        foreground = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
        if (foreground?.get() === activity) foreground = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
