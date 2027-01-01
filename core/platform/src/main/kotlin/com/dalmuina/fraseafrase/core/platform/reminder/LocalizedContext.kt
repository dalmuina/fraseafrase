package com.dalmuina.fraseafrase.core.platform.reminder

import android.content.Context

/** Context whose resources are in the interface language, asked on every use because it can change. */
fun interface LocalizedContext {

    fun get(): Context
}
