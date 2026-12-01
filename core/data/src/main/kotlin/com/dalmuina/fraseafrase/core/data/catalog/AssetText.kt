package com.dalmuina.fraseafrase.core.data.catalog

import android.content.Context
import java.io.FileNotFoundException

/** Text of the asset at [path], or `null` if it is missing. */
internal fun Context.readAssetOrNull(path: String): String? =
    try {
        assets.open(path).bufferedReader().use { it.readText() }
    } catch (_: FileNotFoundException) {
        null
    }
