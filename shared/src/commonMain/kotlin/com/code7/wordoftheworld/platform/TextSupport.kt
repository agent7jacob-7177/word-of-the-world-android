package com.code7.wordoftheworld.platform

/** Unicode canonical decomposition (NFD) of [text]. */
expect fun decomposeCanonical(text: String): String

/** Start offsets of each user-perceived character (grapheme cluster) in [text], plus `text.length`. */
expect fun graphemeBoundaries(text: String): List<Int>
