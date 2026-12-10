package com.code7.wordoftheworld.platform

import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The text helpers behind expect/actual give the same answers on Android and iOS. */
class PlatformTextTest {
    @Test
    fun decomposesAccentsCanonically() {
        assertEquals("é", decomposeCanonical("é"))
        assertEquals("abc", decomposeCanonical("abc"))
    }

    @Test
    fun searchNormalizationDropsAccentsAndCase() {
        assertEquals("creme brulee", ExploreViewModel.normalize("Crème Brûlée"))
        assertEquals("smorgasbord", ExploreViewModel.normalize("Smörgåsbord"))
    }

    @Test
    fun graphemeBoundariesKeepClustersTogether() {
        assertEquals(listOf(0, 1, 2), graphemeBoundaries("ab"))
        // Thumbs up + skin tone modifier is one user-perceived character (4 UTF-16 units).
        assertEquals(listOf(0, 4, 5), graphemeBoundaries("👍🏽a"))
        // e + combining acute accent.
        assertEquals(listOf(0, 2), graphemeBoundaries("é"))
        assertEquals(listOf(0), graphemeBoundaries(""))
    }

    @Test
    fun urlHostReadsTheAuthority() {
        assertEquals("en.wiktionary.org", urlHost("https://en.wiktionary.org/wiki/komorebi"))
        assertEquals("example.com", urlHost("http://user@example.com:8080/x"))
        assertNull(urlHost("not a url"))
    }

    @Test
    fun flagsAreRegionalIndicatorPairs() {
        assertEquals("🇯🇵", flagEmoji("jp"))
        assertEquals("", flagEmoji("J1"))
    }
}
