package com.code7.wordoftheworld.platform

import kotlin.time.Clock

/** Wall-clock time in milliseconds since the epoch (replaces `System.currentTimeMillis`). */
fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()
