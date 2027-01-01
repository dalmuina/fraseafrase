package com.dalmuina.fraseafrase.reminder

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Runs the work of a broadcast and always calls [finish] once. A failure is logged instead of crashing the app;
 * [scope] must be supervised so that the handler receives it.
 */
internal fun launchBroadcast(
    scope: CoroutineScope,
    finish: () -> Unit,
    logFailure: (Throwable) -> Unit,
    block: suspend () -> Unit,
) {
    val handler = CoroutineExceptionHandler { _, error -> logFailure(error) }
    scope.launch(handler) {
        try {
            block()
        } finally {
            finish()
        }
    }
}
