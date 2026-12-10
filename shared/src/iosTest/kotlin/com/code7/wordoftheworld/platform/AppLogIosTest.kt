package com.code7.wordoftheworld.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class AppLogIosTest {
    @Test
    fun logsWithoutCrashing() {
        // Used to crash: Kotlin strings went to NSLog as `%@` varargs.
        AppLog.w("Tag", "50% done %@ %s")
        AppLog.e("Tag", "failed", IllegalStateException("boom"))
    }

    @Test
    fun lineHasLevelTagMessageAndError() {
        assertEquals("W/Tag: hello", AppLog.line("W", "Tag", "hello", null))
        assertEquals(
            "E/Tag: failed java.lang.IllegalStateException: boom".replace("java.lang.", "kotlin."),
            AppLog.line("E", "Tag", "failed", IllegalStateException("boom")),
        )
    }
}
