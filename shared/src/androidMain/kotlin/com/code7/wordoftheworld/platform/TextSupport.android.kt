package com.code7.wordoftheworld.platform

import java.text.BreakIterator
import java.text.Normalizer

actual fun decomposeCanonical(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)

actual fun graphemeBoundaries(text: String): List<Int> {
    val iterator = BreakIterator.getCharacterInstance().apply { setText(text) }
    return generateSequence(iterator.first()) { iterator.next().takeIf { it != BreakIterator.DONE } }.toList()
}
