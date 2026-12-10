package com.code7.wordoftheworld.ui.components

private object Flag {
    const val REGIONAL_INDICATOR_A = 0x1F1E6
    const val SUPPLEMENTARY_START = 0x10000
    const val HIGH_SURROGATE_START = 0xD800
    const val LOW_SURROGATE_START = 0xDC00
    const val SURROGATE_BITS = 10
    const val SURROGATE_MASK = 0x3FF
}

/** "JP" -> 🇯🇵. Returns an empty string for anything that is not two ASCII letters. */
fun flagEmoji(countryIso2: String): String {
    val code = countryIso2.uppercase()
    if (code.length != 2 || code.any { it !in 'A'..'Z' }) return ""
    return code.map { codePointToString(Flag.REGIONAL_INDICATOR_A + (it - 'A')) }.joinToString("")
}

/** UTF-16 for a supplementary code point (the regional indicators are all above U+FFFF). */
private fun codePointToString(codePoint: Int): String {
    val offset = codePoint - Flag.SUPPLEMENTARY_START
    val high = Flag.HIGH_SURROGATE_START + (offset shr Flag.SURROGATE_BITS)
    val low = Flag.LOW_SURROGATE_START + (offset and Flag.SURROGATE_MASK)
    return charArrayOf(high.toChar(), low.toChar()).concatToString()
}
