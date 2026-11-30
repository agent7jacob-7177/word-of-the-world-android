package com.code7.wordoftheworld.ui.components

private object Flag {
    const val REGIONAL_INDICATOR_A = 0x1F1E6
}

/** "JP" -> 🇯🇵. Returns an empty string for anything that is not two ASCII letters. */
fun flagEmoji(countryIso2: String): String {
    val code = countryIso2.uppercase()
    if (code.length != 2 || code.any { it !in 'A'..'Z' }) return ""
    return code.map { String(Character.toChars(Flag.REGIONAL_INDICATOR_A + (it - 'A'))) }.joinToString("")
}
