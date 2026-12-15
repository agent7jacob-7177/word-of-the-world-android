package com.code7.wordoftheworld.ui.navigation

import com.code7.wordoftheworld.ui.explore.ExplorePane
import com.code7.wordoftheworld.ui.explore.explorePaneFor
import kotlin.test.Test
import kotlin.test.assertEquals

class ExplorePaneTest {
    @Test
    fun mapsEachNavLayoutToExpectedExplorePane() {
        assertEquals(ExplorePane.Navigate, explorePaneFor(NavLayout.BottomBar))
        assertEquals(ExplorePane.BottomSheet, explorePaneFor(NavLayout.Rail))
        assertEquals(ExplorePane.SidePanel, explorePaneFor(NavLayout.Sidebar))
    }
}
