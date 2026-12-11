package com.code7.wordoftheworld.ui.passport

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.code7.wordoftheworld.appContainer
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.passport_tab_favorites
import com.code7.wordoftheworld.resources.passport_tab_stamps
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.favorites.FavoritesScreen
import com.code7.wordoftheworld.ui.favoritesViewModel
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.launch

private object Tabs {
    const val STAMPS = 0
    val Titles = listOf(Res.string.passport_tab_stamps, Res.string.passport_tab_favorites)
    val Tags = listOf("passport-tab-stamps", "passport-tab-favorites")
}

/** Below this height (landscape phones) the header shrinks to the level row. */
private val CompactHeight = 480.dp

/** Passport tab: map of stamped countries, stamp grid, level bar, and a Favorites tab inside. */
@Composable
fun PassportScreen(
    onOpenWord: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = appContainer()
    val passport: PassportViewModel = viewModel(factory = passportViewModelFactory(container))
    val state by passport.uiState.collectAsState()
    LaunchedEffect(passport) { passport.refresh() }
    PassportContent(
        state = state,
        onOpenWord = onOpenWord,
        favorites = {
            FavoritesScreen(onOpenWord = onOpenWord, viewModel = favoritesViewModel(), showTitle = false)
        },
        modifier = modifier,
    )
}

@Composable
internal fun PassportContent(
    state: PassportUiState,
    onOpenWord: (String) -> Unit,
    favorites: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState { Tabs.Titles.size }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val compact = maxHeight < CompactHeight
        Column(Modifier.fillMaxSize().contentWidth(ContentWidth.Wide)) {
            if (state is PassportUiState.Ready) PassportHero(state, compact)
            PassportTabs(pager)
            PassportPages(pager, state, onOpenWord, favorites, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PassportTabs(pager: PagerState) {
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    TabRow(selectedTabIndex = pager.currentPage, containerColor = MaterialTheme.colorScheme.background) {
        Tabs.Titles.forEachIndexed { index, title ->
            Tab(
                selected = pager.currentPage == index,
                modifier = Modifier.testTag(Tabs.Tags[index]),
                onClick = {
                    scope.launch { if (reduceMotion) pager.scrollToPage(index) else pager.animateScrollToPage(index) }
                },
                text = { Text(stringResource(title)) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Both pages stay composed, so each keeps its scroll position and swiping never shows a blank page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PassportPages(
    pager: PagerState,
    state: PassportUiState,
    onOpenWord: (String) -> Unit,
    favorites: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalPager(
        state = pager,
        // The favourites page has its own top bar; the header above already cleared the status bar.
        modifier = modifier.consumeWindowInsets(WindowInsets.systemBars),
        beyondViewportPageCount = 1,
    ) { page ->
        when {
            page != Tabs.STAMPS -> favorites()
            state is PassportUiState.Ready -> StampsPage(state, onOpenWord)
        }
    }
}
