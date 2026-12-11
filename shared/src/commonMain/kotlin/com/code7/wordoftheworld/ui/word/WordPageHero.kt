package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.chip_learned
import com.code7.wordoftheworld.resources.chip_speakers
import com.code7.wordoftheworld.resources.detail_back
import com.code7.wordoftheworld.resources.practice_play
import com.code7.wordoftheworld.resources.practice_play_description
import com.code7.wordoftheworld.resources.practice_subtitle
import com.code7.wordoftheworld.resources.practice_title
import com.code7.wordoftheworld.ui.components.GradientHero
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette

private object PageHero {
    const val CHIP_ALPHA = 0.18f
    const val PRACTICE_ENTRANCE_INDEX = 6
}

/** What the buttons on the word page do. */
data class WordPageActions(
    val onBack: () -> Unit,
    val onToggleFavorite: () -> Unit,
    /** Null hides the pronounce button, as does a null [voice]. */
    val onPronounce: (() -> Unit)?,
    val onShare: () -> Unit,
    val onPractice: () -> Unit,
    /** Which voice the pronounce button uses, labelled under it; null when nothing can say the word (task 553). */
    val voice: Voice? = null,
)

/**
 * Edge-to-edge continent hero of the word page. [topInset] is the height of the status bar that the
 * gradient runs under.
 */
@Composable
fun WordPageHero(
    word: Word,
    isFavorite: Boolean,
    isLearned: Boolean,
    actions: WordPageActions,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
) {
    val colors = ContinentPalette.of(word.continent)
    GradientHero(
        colors = colors,
        modifier = modifier.fillMaxWidth().wordSharedBounds(word.id),
        cornerRadius = 0.dp,
        contentPadding = 0.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = topInset + 8.dp, bottom = 24.dp),
        ) {
            TopButtons(isFavorite, actions)
            HeroText(word, Modifier.padding(top = 26.dp, start = 4.dp, end = 4.dp))
            val voice = actions.voice
            if (actions.onPronounce != null && voice != null) {
                SayItPill(voice.spokenText(word), colors.end, actions.onPronounce, Modifier.padding(top = 18.dp))
                VoiceLabel(voice, Modifier.padding(top = 4.dp, start = 4.dp))
            }
            StatChips(word, isLearned, Modifier.padding(top = 18.dp))
            PracticeCard(actions.onPractice, Modifier.padding(top = 22.dp))
        }
    }
}

@Composable
private fun TopButtons(
    isFavorite: Boolean,
    actions: WordPageActions,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeroIconButton(
            Icons.AutoMirrored.Filled.ArrowBack,
            stringResource(Res.string.detail_back),
            actions.onBack,
            Modifier.testTag("word-back"),
        )
        Spacer(Modifier.weight(1f))
        FavoriteButton(isFavorite, actions.onToggleFavorite)
        ShareButton(actions.onShare)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatChips(
    word: Word,
    isLearned: Boolean,
    modifier: Modifier = Modifier,
) {
    val learned = if (isLearned) stringResource(Res.string.chip_learned) else null
    val speakers =
        shortSpeakers(word.language.speakersApprox)?.let { stringResource(Res.string.chip_speakers, it) }
    val chips = listOfNotNull(learned, word.language.familyPath.firstOrNull(), speakers)
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { chip ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = PageHero.CHIP_ALPHA),
                contentColor = Color.White,
            ) {
                Text(
                    chip,
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun PracticeCard(
    onPractice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.practice_play_description)
    Surface(
        modifier = modifier.fillMaxWidth().staggeredEntrance(PageHero.PRACTICE_ENTRANCE_INDEX),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                stringResource(Res.string.practice_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
            Text(
                stringResource(Res.string.practice_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onPractice,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(min = 48.dp)
                        .testTag("word-practice")
                        .semantics { contentDescription = description },
            ) {
                Text(stringResource(Res.string.practice_play))
            }
        }
    }
}
