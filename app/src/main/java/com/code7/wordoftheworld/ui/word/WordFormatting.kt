package com.code7.wordoftheworld.ui.word

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.code7.wordoftheworld.R

private val SpeakerCount = Regex("""([\d][\d.,]*)\s*(billion|million|thousand)""", RegexOption.IGNORE_CASE)
private val ScriptSeparator = Regex("""\s*(?:[,;/+&]|\band\b)\s*""")

/** "about 125 million" -> "125 M"; text without a recognisable count is returned unchanged. */
@Composable
fun shortSpeakers(speakersApprox: String): String {
    val match = SpeakerCount.find(speakersApprox) ?: return speakersApprox
    val (number, unit) = match.destructured
    val template =
        when (unit.lowercase()) {
            "billion" -> R.string.speakers_billion_short
            "million" -> R.string.speakers_million_short
            else -> R.string.speakers_thousand_short
        }
    return stringResource(template, number)
}

/** Number of writing systems named in a script description such as "Hiragana, Kanji". */
internal fun scriptCount(script: String): Int =
    script
        .replace(Regex("""\([^)]*\)"""), "")
        .split(ScriptSeparator)
        .count { it.isNotBlank() }

/** Splits a compound form such as "木 + 漏れ + 日" into its parts. */
internal fun formParts(form: String): List<String> = form.split("+").map { it.trim() }.filter { it.isNotEmpty() }
