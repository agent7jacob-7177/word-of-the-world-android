package com.code7.wordoftheworld.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

/** App sandbox directories, created on first use. */
object IosPaths {
    /** Persistent app files (the iOS counterpart of Android's `filesDir`). */
    val filesDir: String by lazy { directory(NSApplicationSupportDirectory) }

    /** Purgeable caches (Android's `cacheDir`). */
    val cacheDir: String by lazy { directory(NSCachesDirectory) }

    @OptIn(ExperimentalForeignApi::class)
    private fun directory(which: NSSearchPathDirectory): String {
        val url: NSURL =
            requireNotNull(
                NSFileManager.defaultManager.URLForDirectory(
                    directory = which,
                    inDomain = NSUserDomainMask,
                    appropriateForURL = null,
                    create = true,
                    error = null,
                ),
            ) { "No sandbox directory $which" }
        return requireNotNull(url.path) { "Sandbox directory $which has no path" }
    }
}
