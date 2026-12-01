package com.code7.wordoftheworld.ui.components

/**
 * Font scale that keeps a long single word on one line instead of clipping it or breaking it mid-word
 * ("Waldeinsamk/eit"). [fitChars] is how many characters fit at full size; never goes below [minScale].
 */
fun fitScale(
    text: String,
    fitChars: Int,
    minScale: Float = 0.6f,
): Float {
    val longest = text.split(' ', '-').maxOf { it.length }
    return if (longest <= fitChars) 1f else (fitChars.toFloat() / longest).coerceAtLeast(minScale)
}
