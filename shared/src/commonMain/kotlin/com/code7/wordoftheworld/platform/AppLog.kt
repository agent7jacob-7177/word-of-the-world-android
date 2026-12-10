package com.code7.wordoftheworld.platform

/** Platform log (Logcat on Android, the unified log on iOS). */
expect object AppLog {
    fun w(
        tag: String,
        message: String,
        error: Throwable? = null,
    )

    fun e(
        tag: String,
        message: String,
        error: Throwable? = null,
    )
}
