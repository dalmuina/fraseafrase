package com.dalmuina.fraseafrase.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives the debug broadcasts that unlock or refund a pack:
 * `adb shell am broadcast -a com.dalmuina.fraseafrase.debug.UNLOCK_PACK --es pack debug
 * -p com.dalmuina.fraseafrase.debug`.
 * Declared only in the debug manifest. Hilt injects the fields before [onReceive] runs.
 */
@AndroidEntryPoint
class DebugPackReceiver : BroadcastReceiver() {

    @Inject
    lateinit var commands: DebugPackCommands

    @Inject
    @field:IoDispatcher
    lateinit var dispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(dispatcher).launch {
            try {
                commands.handle(intent.action, intent.getStringExtra(EXTRA_PACK))
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val EXTRA_PACK = "pack"
    }
}
