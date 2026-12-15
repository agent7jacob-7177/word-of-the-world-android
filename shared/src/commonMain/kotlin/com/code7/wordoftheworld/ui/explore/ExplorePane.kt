package com.code7.wordoftheworld.ui.explore

import com.code7.wordoftheworld.ui.navigation.NavLayout

/** How Explore opens and displays a word detail page for the current navigation layout. */
enum class ExplorePane {
    Navigate,
    SidePanel,
    BottomSheet,
}

/** Chooses the Explore word-detail presentation for [layout]. */
fun explorePaneFor(layout: NavLayout): ExplorePane =
    when (layout) {
        NavLayout.BottomBar -> ExplorePane.Navigate
        NavLayout.Rail -> ExplorePane.BottomSheet
        NavLayout.Sidebar -> ExplorePane.SidePanel
    }
