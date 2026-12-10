package com.code7.wordoftheworld.ui.word

import androidx.compose.runtime.Composable
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.speakers_billion_short
import com.code7.wordoftheworld.resources.speakers_million_short
import com.code7.wordoftheworld.resources.speakers_thousand_short
import com.code7.wordoftheworld.ui.res.stringResource

private val SpeakerCount =
    Regex("""([\d][\d.,]*(?:\s*[–-]\s*\d[\d.,]*)?)\s*(billion|million|thousand)""", RegexOption.IGNORE_CASE)

/** A count without a unit, e.g. "about 150,000" or "350,000–450,000". */
private val PlainCount =
    Regex("""(?:(?:about|over|at least|almost|up to|under) )?\d[\d.,]*(?:–\d[\d.,]*)?""", RegexOption.IGNORE_CASE)

private object Bidi {
    /** Right-to-left scripts: Hebrew, Arabic, Syriac, Thaana, N'Ko and their presentation forms. */
    const val RTL_LETTERS = "\u0590-\u08FF\uFB1D-\uFDFF\uFE70-\uFEFF"
    const val FIRST_STRONG_ISOLATE = '\u2068'
    const val POP_DIRECTIONAL_ISOLATE = '\u2069'

    /** A run of right-to-left words, including the spaces and joiners between them. */
    val RtlRun = Regex("[$RTL_LETTERS]+(?:[\\s\u200C\u200D]+[$RTL_LETTERS]+)*")
    val RtlLetter = Regex("[$RTL_LETTERS]")
}

private val ScriptSeparator = Regex("""\s*(?:[,;/+&]|\band\b)\s*""")

/** "about 125 million" -> "125 M"; a plain count is kept; null when there is no usable number to show. */
@Composable
fun shortSpeakers(speakersApprox: String): String? {
    val match = SpeakerCount.find(speakersApprox) ?: return plainCount(speakersApprox)
    val (number, unit) = match.destructured
    val template =
        when (unit.lowercase()) {
            "billion" -> Res.string.speakers_billion_short
            "million" -> Res.string.speakers_million_short
            else -> Res.string.speakers_thousand_short
        }
    return stringResource(template, number)
}

private fun plainCount(speakersApprox: String): String? =
    speakersApprox.trim().takeIf { text ->
        PlainCount.matches(text) && text.any { it in '1'..'9' }
    }

/** Number of writing systems named in a script description such as "Hiragana, Kanji". */
internal fun scriptCount(script: String): Int =
    script
        .replace(Regex("""\([^)]*\)"""), "")
        .split(ScriptSeparator)
        .count { it.isNotBlank() }

/** Splits a compound form such as "木 + 漏れ + 日" into its parts. */
internal fun formParts(form: String): List<String> = form.split("+").map { it.trim() }.filter { it.isNotEmpty() }

/**
 * Wraps each right-to-left run of a mixed form such as "قهوه آلتی (ḳahve altı)" in Unicode isolates
 * (FSI ... PDI). Without them the leading Arabic makes the whole line right-to-left, which moves the Latin
 * transliteration in front and mirrors its parentheses. Text that is entirely in one direction is unchanged.
 */
internal fun isolateRtlRuns(text: String): String {
    val mixed =
        Bidi.RtlLetter.containsMatchIn(text) &&
            text.any { it.isLetter() && !Bidi.RtlLetter.matches(it.toString()) }
    return if (mixed) {
        Bidi.RtlRun.replace(text) { "${Bidi.FIRST_STRONG_ISOLATE}${it.value}${Bidi.POP_DIRECTIONAL_ISOLATE}" }
    } else {
        text
    }
}
