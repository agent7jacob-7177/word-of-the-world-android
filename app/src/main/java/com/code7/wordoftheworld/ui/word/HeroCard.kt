package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
    GradientHero(colors, modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            HeroText(word)
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Hidden when the device cannot speak this language.
                onPronounce?.let { SayItPill(word.word, colors.end, it) }
                Spacer(Modifier.weight(1f))
                FavoriteButton(isFavorite, onToggleFavorite)
                ShareButton(onShare)
            }
            if (onPronounce != null) VoiceLabel(voice, Modifier.padding(top = 4.dp, start = 4.dp))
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
