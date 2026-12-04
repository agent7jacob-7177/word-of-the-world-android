package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.components.GradientHero
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme

/** Today's hero: the word on its continent gradient, with the pronounce, favourite and share actions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroCard(
    word: Word,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPronounce: (() -> Unit)?,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    voice: Voice = Voice.Synthetic,
) {
    val colors = ContinentPalette.of(word.continent)
    val listen = rememberListenState(word.id, voice)
    GradientHero(colors, modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            HeroText(word)
            // Always shown in the app; with no voice on the phone a tap explains how to add one. At large font sizes
            // on a narrow screen, heart and share wrap below the pill instead of being pushed off the card.
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                onPronounce?.let { SayItPill(word.word, colors.end, { listen.listen(it) }, speaks = listen.speaks) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FavoriteButton(isFavorite, onToggleFavorite)
                    ShareButton(onShare)
                }
            }
            if (onPronounce != null) {
                ListenNote(voice, listen, word.language.name, Modifier.padding(top = 4.dp, start = 4.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HeroCardPreview() {
    WordOfTheWorldTheme {
        HeroCard(
            word = SampleKomorebi,
            isFavorite = false,
            onToggleFavorite = {},
            onPronounce = {},
            onShare = {},
        )
    }
}
