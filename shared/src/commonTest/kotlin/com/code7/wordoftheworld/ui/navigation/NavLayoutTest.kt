package com.code7.wordoftheworld.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class NavLayoutTest {
    private data class LayoutCase(
        val label: String,
        val widthDp: Float,
        val heightDp: Float,
        val expected: NavLayout,
    )

    @Test
    fun deviceWindowSizesChooseExpectedNavLayout() {
        val cases =
            listOf(
                LayoutCase("phone portrait", 412f, 915f, NavLayout.BottomBar),
                LayoutCase("phone landscape", 915f, 412f, NavLayout.BottomBar),
                LayoutCase("iPad Pro 13 portrait", 1032f, 1376f, NavLayout.Rail),
                LayoutCase("iPad Pro 13 landscape", 1376f, 1032f, NavLayout.Sidebar),
                LayoutCase("iPad Pro 11 portrait", 834f, 1210f, NavLayout.Rail),
                LayoutCase("iPad Pro 11 landscape", 1210f, 834f, NavLayout.Sidebar),
                LayoutCase("iPad mini portrait", 744f, 1133f, NavLayout.Rail),
                LayoutCase("iPad mini landscape", 1133f, 744f, NavLayout.Sidebar),
                LayoutCase("Android tablet portrait", 800f, 1280f, NavLayout.Rail),
                LayoutCase("Android tablet landscape", 1280f, 800f, NavLayout.Sidebar),
            )

        for (case in cases) {
            assertEquals(
                expected = case.expected,
                actual = navLayoutFor(case.widthDp, case.heightDp),
                message = "${case.label} (${case.widthDp}x${case.heightDp})",
            )
        }
    }

    @Test
    fun thresholdBoundariesFollowMinimumWidthAndHeight() {
        assertEquals(NavLayout.BottomBar, navLayoutFor(599.9f, 480f))
        assertEquals(NavLayout.BottomBar, navLayoutFor(1200f, 479.9f))
        assertEquals(NavLayout.Rail, navLayoutFor(600f, 480f))
        assertEquals(NavLayout.Rail, navLayoutFor(1099.9f, 480f))
        assertEquals(NavLayout.Sidebar, navLayoutFor(1100f, 480f))
    }
}
