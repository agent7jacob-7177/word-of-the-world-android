package com.code7.wordoftheworld.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguageTagsTest {
    @Test
    fun `known codes map to BCP-47 tags`() {
        val expected =
            mapOf(
                "jpn" to "ja",
                "kor" to "ko",
                "hin" to "hi",
                "tam" to "ta",
                "heb" to "he",
                "deu" to "de",
                "por" to "pt",
                "zul" to "zu",
                "mon" to "mn",
            )
        expected.forEach { (iso, tag) -> assertEquals(iso, tag, LanguageTags.bcp47For(iso)) }
    }

    @Test
    fun `aliases map to the same tag`() {
        val aliases =
            listOf(
                Triple("zho", "cmn", "zh"),
                Triple("ara", "arb", "ar"),
                Triple("pes", "fas", "fa"),
                Triple("hrv", "hbs", "hr"),
                Triple("nob", "nor", "nb"),
                Triple("msa", "zsm", "ms"),
                Triple("fil", "tgl", "fil"),
                Triple("swh", "swa", "sw"),
            )
        aliases.forEach { (first, second, tag) ->
            assertEquals(first, tag, LanguageTags.bcp47For(first))
            assertEquals(second, tag, LanguageTags.bcp47For(second))
        }
    }

    @Test
    fun `unknown codes map to null`() {
        assertNull(LanguageTags.bcp47For("xxx"))
        assertNull(LanguageTags.bcp47For("lat"))
        assertNull(LanguageTags.bcp47For("ja"))
        assertNull(LanguageTags.bcp47For(""))
    }
}
