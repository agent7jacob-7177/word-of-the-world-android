package com.code7.wordoftheworld.domain.quiz

import org.junit.Assert.assertEquals
import org.junit.Test

class WordPieceTest {
    @Test
    fun `origin names the era when the pack has one`() {
        assertEquals("Old Japanese, 800s", WordPiece("ko", "Old Japanese", "800s").origin)
    }

    @Test
    fun `origin leaves out an unknown era`() {
        assertEquals("German", WordPiece("Wald", "German", "unknown").origin)
        assertEquals("German", WordPiece("Wald", "German", "").origin)
    }
}
