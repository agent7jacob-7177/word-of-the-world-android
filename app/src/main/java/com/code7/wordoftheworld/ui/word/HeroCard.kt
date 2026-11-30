package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroCard(
    word: Word,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPronounce: (() -> Unit)?,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WordHeader(word)
            Spacer(modifier = Modifier.height(8.dp))
            MeaningSection(word)
            Spacer(modifier = Modifier.height(8.dp))
            IconButtonRow(
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onPronounce = onPronounce,
                onShare = onShare,
            )
        }
    }
}

@Composable
private fun WordHeader(word: Word) {
    val heroDescription =
        if (word.transliteration.isNotEmpty()) {
            "${word.word}, ${word.transliteration}"
        } else {
            word.word
        }
    Text(
        text = word.word,
        style = MaterialTheme.typography.displayMedium,
        modifier = Modifier.semantics { contentDescription = heroDescription },
    )
    if (word.transliteration.isNotEmpty() && word.transliteration != word.word) {
        Text(
            text = word.transliteration,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
    word.ipa?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
    Text(
        text = "${word.partOfSpeech.name.lowercase()} · ${word.language.name}",
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun MeaningSection(word: Word) {
    Text(
        text = word.meaning,
        style = MaterialTheme.typography.titleLarge,
    )
    word.literalMeaning?.let { literal ->
        Text(
            text = stringResource(R.string.literally_fmt, literal),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
    word.example?.let { example ->
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = example.text,
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                ),
        )
        Text(
            text = example.translation,
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IconButtonRow(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPronounce: (() -> Unit)?,
    onShare: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FavoriteButton(
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
        )
        onPronounce?.let { pronounce ->
            PronounceButton(onPronounce = pronounce)
        }
        Spacer(modifier = Modifier.weight(1f))
        ShareButton(onShare = onShare)
    }
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
) {
    var currentFavorite by remember { mutableStateOf(isFavorite) }
    val stateDesc =
        stringResource(
            if (currentFavorite) R.string.a11y_favorite_on else R.string.a11y_favorite_off,
        )
    IconButton(
        onClick = {
            currentFavorite = !currentFavorite
            onToggleFavorite()
        },
        modifier = Modifier.size(48.dp).semantics { stateDescription = stateDesc },
    ) {
        Icon(
            imageVector =
                if (currentFavorite) {
                    Icons.Filled.Favorite
                } else {
                    Icons.Outlined.FavoriteBorder
                },
            contentDescription =
                stringResource(
                    if (currentFavorite) {
                        R.string.remove_favorite
                    } else {
                        R.string.add_favorite
                    },
                ),
            tint =
                if (currentFavorite) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
        )
    }
}

@Composable
private fun PronounceButton(onPronounce: () -> Unit) {
    IconButton(
        onClick = onPronounce,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.VolumeUp,
            contentDescription = stringResource(R.string.pronounce),
        )
    }
}

@Composable
private fun ShareButton(onShare: () -> Unit) {
    IconButton(
        onClick = onShare,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = stringResource(R.string.share),
        )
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

@Preview(showBackground = true)
@Composable
private fun HeroCardFavoritedPreview() {
    WordOfTheWorldTheme {
        HeroCard(
            word = SampleKomorebi,
            isFavorite = true,
            onToggleFavorite = {},
            onPronounce = {},
            onShare = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HeroCardNoPronouncePreview() {
    WordOfTheWorldTheme {
        HeroCard(
            word = SampleKomorebi,
            isFavorite = false,
            onToggleFavorite = {},
            onPronounce = null,
            onShare = {},
        )
    }
}
