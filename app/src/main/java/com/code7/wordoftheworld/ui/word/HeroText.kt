package com.code7.wordoftheworld.ui.word

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.quiz.rememberReduceMotion
import java.text.BreakIterator

private object Reveal {
    const val START_DELAY_MS = 350
    const val LETTER_STEP_MS = 140
    const val LETTER_FADE_MS = 500

    /** Long words reveal faster so that the whole reveal stays short. */
    const val MAX_STAGGER_MS = 900
    const val SOFT_ALPHA = 0.85f
    const val FAINT_ALPHA = 0.8f
    const val MAX_PHRASE_LINES = 3
}

private val WordSize = 54.sp
private val MinWordSize = 26.sp

/** Kicker, native word, romanisation + IPA, meaning and literal meaning, in white for a gradient. */
@Composable
internal fun HeroText(
    word: Word,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Kicker(word)
        RevealingWord(word, Modifier.padding(top = 8.dp))
        Pronunciation(word)
        Text(
            word.meaning,
            Modifier.padding(top = 14.dp),
            color = Color.White,
            style =
                MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
        )
        word.literalMeaning?.let {
            Text(
                stringResource(R.string.literally_fmt, it),
                Modifier.padding(top = 4.dp),
                color = Color.White.copy(alpha = Reveal.FAINT_ALPHA),
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
            )
        }
    }
}

@Composable
private fun Kicker(word: Word) {
    val flag =
        word.regions
            .firstOrNull()
            ?.let { flagEmoji(it.countryIso2) }
            .orEmpty()
    val text =
        stringResource(R.string.word_kicker, flag, word.language.name, word.partOfSpeech.name.lowercase())
    Text(
        text.trim().uppercase(),
        color = Color.White.copy(alpha = Reveal.SOFT_ALPHA),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.14.em),
    )
}

@Composable
private fun Pronunciation(word: Word) {
    val romanisation = word.transliteration.takeIf { it.isNotEmpty() && it != word.word }
    val line = listOfNotNull(romanisation, word.ipa).joinToString(" · ")
    if (line.isNotEmpty()) {
        Text(
            line,
            Modifier.padding(top = 4.dp),
            color = Color.White.copy(alpha = Reveal.SOFT_ALPHA),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/**
 * The native word, faded in letter by letter the first time it is shown. It stays a single text so that
 * complex scripts keep their shaping and screen readers hear one word.
 */
@Composable
private fun RevealingWord(
    word: Word,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    var revealed by rememberSaveable(word.id) { mutableStateOf(false) }
    val boundaries = remember(word.word) { graphemeBoundaries(word.word) }
    val letters = boundaries.size - 1
    val step = minOf(Reveal.LETTER_STEP_MS, Reveal.MAX_STAGGER_MS / letters.coerceAtLeast(1))
    val totalMs = step * (letters - 1).coerceAtLeast(0) + Reveal.LETTER_FADE_MS
    val skip = reduceMotion || revealed
    val elapsed = remember(word.id) { Animatable(if (skip) totalMs.toFloat() else 0f) }
    LaunchedEffect(word.id) {
        if (!skip) {
            elapsed.animateTo(totalMs.toFloat(), tween(totalMs, Reveal.START_DELAY_MS, LinearEasing))
        }
        revealed = true
    }
    val description =
        if (word.transliteration.isNotEmpty()) "${word.word}, ${word.transliteration}" else word.word
    val isPhrase = word.word.trim().contains(' ')
    Text(
        text = revealText(word.word, boundaries, elapsed.value, step, totalMs),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        color = Color.White,
        maxLines = if (isPhrase) Reveal.MAX_PHRASE_LINES else 1,
        softWrap = isPhrase,
        autoSize = TextAutoSize.StepBased(minFontSize = MinWordSize, maxFontSize = WordSize),
        style =
            MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                lineHeight = 1.15.em,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
    )
}

private fun revealText(
    text: String,
    boundaries: List<Int>,
    elapsed: Float,
    step: Int,
    totalMs: Int,
): AnnotatedString {
    if (elapsed >= totalMs) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        boundaries.zipWithNext().forEachIndexed { index, (start, end) ->
            val alpha = ((elapsed - index * step) / Reveal.LETTER_FADE_MS).coerceIn(0f, 1f)
            addStyle(SpanStyle(color = Color.White.copy(alpha = alpha)), start, end)
        }
    }
}

private fun graphemeBoundaries(text: String): List<Int> {
    val iterator = BreakIterator.getCharacterInstance().apply { setText(text) }
    return generateSequence(iterator.first()) { iterator.next().takeIf { it != BreakIterator.DONE } }.toList()
}
