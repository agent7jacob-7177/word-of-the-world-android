package com.code7.wordoftheworld.ui.components

import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DesignSystemTest {
    @Test
    fun flagEmoji() {
        assertEquals("🇯🇵", flagEmoji("jp"))
        assertEquals("", flagEmoji("J"))
        assertEquals("", flagEmoji("1A"))
    }

    @Test
    fun everyContinentHasItsOwnColours() {
        val starts = Continent.entries.map { ContinentPalette.of(it).start }
        assertEquals(starts.size, starts.toSet().size)
        assertNotEquals(ContinentPalette.of(Continent.ASIA).start, ContinentPalette.of(Continent.ASIA).end)
    }
}
