package com.code7.wordoftheworld.platform

import platform.Foundation.NSLog

actual object AppLog {
    actual fun w(
        tag: String,
        message: String,
        error: Throwable?,
    ) = log("W", tag, message, error)

    actual fun e(
        tag: String,
        message: String,
        error: Throwable?,
    ) = log("E", tag, message, error)

    // Kotlin strings passed as C varargs are not NSStrings, so `%@` arguments crash (EXC_BAD_ACCESS):
    // the line is built in Kotlin and passed as the format, with `%` escaped.
    private fun log(
        level: String,
        tag: String,
        message: String,
        error: Throwable?,
    ) {
        NSLog(line(level, tag, message, error).replace("%", "%%"))
    }

    internal fun line(
        level: String,
        tag: String,
        message: String,
        error: Throwable?,
    ): String = "$level/$tag: $message" + (error?.let { " $it" } ?: "")
}
