package com.dalmuina.fraseafrase.core.data.purchases

import android.app.Activity

/** Activity in the foreground, needed by Play to show the purchase flow. Implemented in `:app` (ADR-0010). */
fun interface ForegroundActivityProvider {

    /** `null` if no screen is in the foreground. */
    fun current(): Activity?
}
