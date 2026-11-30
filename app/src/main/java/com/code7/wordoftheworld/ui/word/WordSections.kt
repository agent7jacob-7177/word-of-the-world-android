package com.code7.wordoftheworld.ui.word

import androidx.compose.runtime.Composable
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.origin.OriginTimeline

/** The body of one [section] of the word page. */
@Composable
internal fun WordSectionContent(
    section: WordSection,
    word: Word,
    onOpenSource: (String) -> Unit,
) {
    when (section) {
        WordSection.ORIGIN -> OriginTimeline(word.etymology)
        WordSection.MAP -> MapSection(word.language, word.regions)
        WordSection.CULTURE -> CultureSection(word.culture, example = word.example)
        WordSection.FACTS -> FactsSection(word.facts, onOpenSource, continent = word.continent)
        WordSection.SOURCES -> SourcesFooter(word.sources, onOpenSource = onOpenSource)
    }
}
