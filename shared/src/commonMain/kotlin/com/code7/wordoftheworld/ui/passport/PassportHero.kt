package com.code7.wordoftheworld.ui.passport

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.passport_countries
import com.code7.wordoftheworld.resources.passport_counts
import com.code7.wordoftheworld.resources.passport_kicker
import com.code7.wordoftheworld.resources.passport_level
import com.code7.wordoftheworld.resources.passport_level_progress
import com.code7.wordoftheworld.resources.passport_stamps
import com.code7.wordoftheworld.resources.passport_streak
import com.code7.wordoftheworld.resources.passport_streak_description
import com.code7.wordoftheworld.resources.passport_xp
import com.code7.wordoftheworld.ui.components.GradientHero
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.quiz.QuizMotion
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette

private object HeroStyle {
    const val TRACK_ALPHA = 0.28f
    const val GROW_MS = 1_000
}

/** Stamp and country counts, streak and level, coloured by the continent of the newest stamp. */
@Composable
internal fun PassportHero(
    state: PassportUiState.Ready,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val continent = state.stamps.firstNotNullOfOrNull { it.continent } ?: Continent.ASIA
    GradientHero(
        colors = ContinentPalette.of(continent),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).staggeredEntrance(0),
        contentPadding = if (compact) 12.dp else 20.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!compact) HeroTitle(state)
            LevelRow(state.progress)
        }
    }
}

@Composable
private fun HeroTitle(state: PassportUiState.Ready) {
    val stamps = state.stamps.size
    val countries = state.countries.size
    Column(Modifier.staggeredEntrance(1), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(Res.string.passport_kicker).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.7.sp),
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Text(
            stringResource(
                Res.string.passport_counts,
                pluralStringResource(Res.plurals.passport_stamps, stamps, stamps),
                pluralStringResource(Res.plurals.passport_countries, countries, countries),
            ),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
    }
}

@Composable
private fun LevelRow(progress: Progress) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            HeroLabel(stringResource(Res.string.passport_level, progress.level), Modifier.weight(1f))
            HeroLabel(stringResource(Res.string.passport_xp, progress.xp))
            val streak = stringResource(Res.string.passport_streak_description, progress.streak)
            HeroLabel(
                stringResource(Res.string.passport_streak, progress.streak),
                Modifier.clearAndSetSemantics { contentDescription = streak },
            )
        }
        LevelBar(progress)
    }
}

@Composable
private fun HeroLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
    )
}

/** Grows from empty to the progress within the current level. */
@Composable
private fun LevelBar(progress: Progress) {
    val reduceMotion = rememberReduceMotion()
    var started by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { started = true }
    val fraction by animateFloatAsState(
        targetValue = if (started) progress.levelProgress else 0f,
        animationSpec = QuizMotion.smooth(reduceMotion, HeroStyle.GROW_MS),
        label = "level",
    )
    val description = stringResource(Res.string.passport_level_progress, progress.level + 1)
    Box(
        Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = HeroStyle.TRACK_ALPHA))
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(progress.levelProgress, 0f..1f)
            },
    ) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Color.White, CircleShape))
    }
}
