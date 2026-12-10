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
