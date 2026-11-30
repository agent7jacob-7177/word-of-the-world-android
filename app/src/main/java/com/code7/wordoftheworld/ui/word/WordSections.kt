package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.map.WorldMapSection
import com.code7.wordoftheworld.ui.origin.OriginTimeline

fun LazyListScope.fullWordSections(
    word: Word,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    item {
        OriginTimeline(word.etymology, modifier = modifier)
    }
    item {
        WorldMapSection(word.regions, modifier = modifier)
    }
    item {
        LanguageSection(word.language, word.regions, modifier = modifier)
    }
    item {
        CultureSection(word.culture, modifier = modifier)
    }
    item {
        FactsSection(word.facts, onOpenSource, modifier = modifier)
    }
    item {
        SourcesFooter(word.sources, onOpenSource = onOpenSource, modifier = modifier)
    }
}
