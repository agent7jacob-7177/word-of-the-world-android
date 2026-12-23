package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import kotlinx.coroutines.delay

internal val WordPageMaxWidth = ContentWidth.Reading
private val SectionSpacing = 6.dp
private val ScreenMargin = 14.dp

private object Entrance {
    const val WINDOW_MS = 1_500L
    const val TABS_INDEX = 2
}

internal object WordPageKeys {
    const val TABS = "tabs"

    /** Test tag of the page's scrolling list. */
    const val PAGE_TAG = "word_page"

    /** Test tag of the "Use in a sentence" card (task 552). */
    const val ENGLISH_USAGE_TAG = "english_usage"
}

/** What differs between Today and the word page around the shared tabs and sections. */
data class WordPageLayout(
    /** Optional content above the hero. */
    val header: (@Composable () -> Unit)? = null,
    /** True when the hero runs from edge to edge instead of being a card with margins. */
    val fullBleedHero: Boolean = false,
    /** Status bar height when the page is drawn under it; the pinned tabs stay below it. */
    val topInset: Dp = 0.dp,
    /** Optional content after the last section. */
    val footer: (@Composable () -> Unit)? = null,
    /** Extra space at the end, for content that floats over the bottom of the page. */
    val bottomSpace: Dp = 0.dp,
)

/** A word's page: [hero], sticky section tabs and the sections, centred and capped for tablets. */
@Composable
fun WordContent(
    word: Word,
    onOpenSource: (String) -> Unit,
    hero: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    layout: WordPageLayout = WordPageLayout(),
    listState: LazyListState = rememberLazyListState(),
    /** What the user's scroll into a [WordSection] plays; null for nothing. */
    sectionEvent: (WordSection) -> FeedbackEvent? = { FeedbackEvent.TICK },
) {
    // Items slide in when the page opens, but not again when they scroll back into view.
    var opening by remember(word.id) { mutableStateOf(true) }
    LaunchedEffect(word.id) {
        delay(Entrance.WINDOW_MS)
        opening = false
    }
    val tabs = rememberSectionTabsState(listState, layout, word.id, sectionEvent)

    fun entrance(index: Int): Modifier = if (opening) Modifier.staggeredEntrance(index, word.id) else Modifier
    Box(modifier.fillMaxSize().background(pageColor())) {
        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .testTag(WordPageKeys.PAGE_TAG)
                    .fillMaxSize()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = WordPageMaxWidth)
                    .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 12.dp + layout.bottomSpace),
        ) {
            heroItems(layout, hero, ::entrance)
            stickyHeader(key = WordPageKeys.TABS) {
                PinnedTabs(tabs, pageColor(), entrance(Entrance.TABS_INDEX))
            }
            WordSection.entries.forEachIndexed { index, section ->
                item(key = section.key) {
                    val itemModifier = Modifier.padding(horizontal = ScreenMargin, vertical = SectionSpacing)
                    Box(entrance(Entrance.TABS_INDEX + 1 + index).then(itemModifier)) {
                        WordSectionContent(section, word, onOpenSource)
                    }
                }
            }
            layout.footer?.let { footer ->
                item(key = "footer") {
                    Box(Modifier.padding(horizontal = ScreenMargin, vertical = SectionSpacing)) { footer() }
                }
            }
        }
    }
}

/** Slightly tinted background so that the surface-coloured cards stand out. */
@Composable
private fun pageColor(): Color = MaterialTheme.colorScheme.surfaceContainer

private fun LazyListScope.heroItems(
    layout: WordPageLayout,
    hero: @Composable () -> Unit,
    entrance: (Int) -> Modifier,
) {
    layout.header?.let { header ->
        item(key = "header") { Box(entrance(0)) { header() } }
    }
    item(key = "hero") {
        if (layout.fullBleedHero) {
            // No entrance: the hero is the target of the shared-element transition.
            hero()
        } else {
            Box(entrance(1).padding(horizontal = ScreenMargin, vertical = SectionSpacing)) { hero() }
        }
    }
}
