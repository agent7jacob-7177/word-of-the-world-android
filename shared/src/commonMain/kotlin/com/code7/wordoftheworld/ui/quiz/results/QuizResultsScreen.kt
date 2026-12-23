package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.platform.LightStatusBarIcons
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.results_already_stamped_note
import com.code7.wordoftheworld.resources.results_headline_partial
import com.code7.wordoftheworld.resources.results_headline_perfect
import com.code7.wordoftheworld.resources.results_kicker_daily
import com.code7.wordoftheworld.resources.results_kicker_replay
import com.code7.wordoftheworld.resources.results_practice_note
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette

private object Results {
    val MinGap = 16.dp
    val PopEasing = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)
    const val POP_START_SCALE = 0.4f
    const val BUTTONS_ENTRANCE_INDEX = 10
}

private val QuizResultsState.isPerfect: Boolean get() = total > 0 && correct == total

/** Last page of the quiz: score, rewards and, after a first daily quiz, the new passport stamp. */
@Composable
fun QuizResultsScreen(
    state: QuizResultsState,
    onShareStamp: () -> Unit,
    onOpenPassport: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
) {
    if (topInset > 0.dp) LightStatusBarIcons()
    val scheme = MaterialTheme.colorScheme
    val continent = state.word.continent
    val colors = remember(continent, scheme) { resultsColors(ContinentPalette.of(continent), scheme) }
    val timeMs = rememberResultsTime()
    ResultsFeedback(state, timeMs)
    Box(modifier.fillMaxSize().background(colors.background)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = topInset)
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .contentWidth(ContentWidth.Narrow),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ResultsBody(state, colors, timeMs, Modifier.weight(1f))
            ResultsButtons(
                hasStamp = state.record.newStamp != null,
                colors = colors,
                onShareStamp = onShareStamp,
                onOpenPassport = onOpenPassport,
                onDone = onDone,
                modifier = Modifier.staggeredEntrance(Results.BUTTONS_ENTRANCE_INDEX),
            )
        }
        if (state.isPerfect) Confetti(colors, timeMs, Modifier.matchParentSize())
    }
}

/** Scrolls on short screens (landscape, large fonts); the buttons below always stay in view. */
@Composable
private fun ResultsBody(
    state: QuizResultsState,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        // The gaps share spare height; the padding is what remains of them on short screens.
        val gap = Modifier.padding(vertical = Results.MinGap / 2)
        Kicker(state.mode, colors, gap)
        ScoreRing(state.correct, state.total, colors, timeMs, gap)
        Headline(state, colors, timeMs, gap)
        StatChips(state.record, colors, timeMs, gap)
        StampOrNote(state, colors, timeMs, gap)
    }
}

@Composable
private fun Kicker(
    mode: QuizMode,
    colors: ResultsColors,
    modifier: Modifier,
) {
    val text =
        when (mode) {
            QuizMode.DAILY -> Res.string.results_kicker_daily
            QuizMode.REPLAY -> Res.string.results_kicker_replay
        }
    Text(
        text = stringResource(text).uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        color = colors.mint,
        textAlign = TextAlign.Center,
        modifier = modifier.staggeredEntrance(0),
    )
}

@Composable
private fun Headline(
    state: QuizResultsState,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier,
) {
    val text =
        if (state.isPerfect) {
            stringResource(Res.string.results_headline_perfect)
        } else {
            stringResource(Res.string.results_headline_partial, state.correct, state.total)
        }
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        color = colors.text,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .popIn(timeMs)
                .semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
    )
}

private fun Modifier.popIn(timeMs: () -> Float): Modifier =
    graphicsLayer {
        val raw = ResultsTimeline.progress(timeMs(), ResultsTimeline.HEADLINE_START_MS, ResultsTimeline.HEADLINE_MS)
        alpha = raw
        scaleX = Results.POP_START_SCALE + (1f - Results.POP_START_SCALE) * Results.PopEasing.transform(raw)
        scaleY = scaleX
    }

@Composable
private fun StampOrNote(
    state: QuizResultsState,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier,
) {
    val stamp = state.record.newStamp
    when {
        stamp != null -> {
            PassportStamp(state.word, stamp, colors, timeMs, modifier.padding(vertical = 8.dp))
        }

        state.mode == QuizMode.REPLAY -> {
            Note(
                stringResource(Res.string.results_practice_note),
                colors,
                timeMs,
                modifier,
            )
        }

        else -> {
            Note(stringResource(Res.string.results_already_stamped_note), colors, timeMs, modifier)
        }
    }
}

@Composable
private fun Note(
    text: String,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.text,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .graphicsLayer {
                    alpha =
                        ResultsTimeline.progress(
                            timeMs(),
                            ResultsTimeline.STAMP_START_MS,
                            ResultsTimeline.STAMP_MS,
                        )
                }.background(colors.chip, RoundedCornerShape(percent = 50))
                .padding(horizontal = 20.dp, vertical = 12.dp),
    )
}
