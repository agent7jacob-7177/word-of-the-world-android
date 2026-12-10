package com.code7.wordoftheworld.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.decomposedStringWithCanonicalMapping
import platform.Foundation.rangeOfComposedCharacterSequenceAtIndex

@OptIn(BetaInteropApi::class)
actual fun decomposeCanonical(text: String): String =
    NSString.create(string = text).decomposedStringWithCanonicalMapping

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun graphemeBoundaries(text: String): List<Int> {
    val string = NSString.create(string = text)
    val boundaries = mutableListOf(0)
    var index = 0
    while (index < text.length) {
        val end =
            string
                .rangeOfComposedCharacterSequenceAtIndex(
                    index.toULong(),
                ).useContents { (location + length).toInt() }
        boundaries += end
        index = end
    }
    return boundaries
}
