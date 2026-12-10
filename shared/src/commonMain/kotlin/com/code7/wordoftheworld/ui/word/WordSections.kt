package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.origin.OriginTimeline

/** Space between the culture card and "Use in a sentence", twice the margin between page sections. */
private val CardGap = 12.dp

/** The body of one [section] of the word page. */
@Composable
internal fun WordSectionContent(
    section: WordSection,
    word: Word,
    onOpenSource: (String) -> Unit,
) {
    when (section) {
        WordSection.ORIGIN -> {
            OriginTimeline(word.etymology)
        }

        WordSection.MAP -> {
            MapSection(word.language, word.regions)
        }

        WordSection.CULTURE -> {
            // "Use in a sentence" only for words used in English (task 552).
            Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
                CultureSection(word.culture, example = word.example)
                word.english?.let { EnglishUsageSection(it, onOpenSource) }
            }
        }

        WordSection.FACTS -> {
            FactsSection(word.facts, onOpenSource, continent = word.continent)
        }

        WordSection.SOURCES -> {
            SourcesFooter(word.sources, onOpenSource = onOpenSource)
        }
    }
}
