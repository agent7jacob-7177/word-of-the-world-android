package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word

private val MaxContentWidth = 640.dp

@Composable
fun WordContent(
    word: Word,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPronounce: (() -> Unit)?,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    header: LazyListScope.() -> Unit = {},
    sections: LazyListScope.(Word) -> Unit = {},
) {
    LazyColumn(
        // Centred and capped so that lines stay readable on tablets.
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        header()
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
