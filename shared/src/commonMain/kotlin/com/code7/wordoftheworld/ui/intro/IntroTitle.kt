package com.code7.wordoftheworld.ui.intro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LetterRise = 14.dp

/**
 * [title] with its letters rising one after another as [timeMs] advances. Lines break between words only,
 * and screen readers hear the title as one heading.
 */
@Composable
internal fun IntroTitle(
    title: String,
    timeMs: () -> Float,
    modifier: Modifier = Modifier,
) {
    val words = title.split(' ')
    FlowRow(
        modifier =
            modifier.clearAndSetSemantics {
                text = AnnotatedString(title)
                heading()
            },
        horizontalArrangement = Arrangement.Center,
    ) {
        var index = 0
        words.forEachIndexed { wordIndex, word ->
            Row {
                val shown = if (wordIndex < words.lastIndex) "$word " else word
                shown.forEach { letter ->
                    val start = IntroTimeline.LETTERS_START_MS + index++ * IntroTimeline.LETTER_STEP_MS
                    Text(
                        text = letter.toString(),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        modifier =
                            Modifier.graphicsLayer {
                                val progress = IntroTimeline.progress(timeMs(), start, IntroTimeline.LETTER_MS)
                                alpha = progress
                                translationY = (1f - progress) * LetterRise.toPx()
                            },
                    )
                }
            }
        }
    }
}
