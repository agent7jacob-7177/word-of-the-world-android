package com.code7.wordoftheworld.platform

import android.util.Log

actual object AppLog {
    actual fun w(
        tag: String,
        message: String,
        error: Throwable?,
    ) {
        Log.w(tag, message, error)
    }

    actual fun e(
        tag: String,
        message: String,
        error: Throwable?,
    ) {
        Log.e(tag, message, error)
    }
}
