package app.patro.data.utils

import co.touchlab.kermit.Logger

/** Logging is off unless the host app turns it on, which both apps only do for debug builds. */
object LogConfig {
    var enabled: Boolean = false
}

fun info(message: Any?, tag: String? = null) {
    if (!LogConfig.enabled) return
    Logger.i(message.toString(), null, tag ?: "Patro")
}

fun err(message: Any?, tag: String? = null) {
    if (!LogConfig.enabled) return
    Logger.e(message.toString(), null, tag ?: "Patro")
}
