package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word

@Composable
fun WordContent(
    word: Word,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPronounce: (() -> Unit)?,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    sections: LazyListScope.(Word) -> Unit = {},
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        item {
            HeroCard(
                word = word,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onPronounce = onPronounce,
                onShare = onShare,
            )
        }
        sections(word)
    }
}
