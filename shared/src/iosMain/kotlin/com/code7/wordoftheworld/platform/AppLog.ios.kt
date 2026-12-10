package com.code7.wordoftheworld.platform

import platform.Foundation.NSLog

actual object AppLog {
    actual fun w(
        tag: String,
        message: String,
        error: Throwable?,
    ) {
        NSLog("W/%@: %@ %@", tag, message, error?.toString() ?: "")
    }

    actual fun e(
        tag: String,
        message: String,
        error: Throwable?,
    ) {
        NSLog("E/%@: %@ %@", tag, message, error?.toString() ?: "")
    }
}
