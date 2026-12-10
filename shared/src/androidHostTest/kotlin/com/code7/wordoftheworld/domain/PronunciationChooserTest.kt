package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Audio
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PronunciationChooserTest {
    private val words: List<Word> by lazy {
        val raw =
            requireNotNull(javaClass.classLoader?.getResource("pack-fixture.json")) { "fixture missing" }.readText()
        Json { ignoreUnknownKeys = true }.decodeFromString(Pack.serializer(), raw).words
    }
    private val withClip get() = words.first { it.id == "saudade-por" }
    private val withoutClip get() = words.first { it.id == "komorebi-jpn" }
    private val bundled = setOf("audio/saudade-por.ogg")

    @Test
    fun `fixture clip carries its credit`() {
        val audio: Audio? = withClip.audio
        assertEquals("audio/saudade-por.ogg", audio?.file)
        assertEquals("MedK1", audio?.author)
        assertEquals("CC0", audio?.licence)
        assertEquals("https://creativecommons.org/publicdomain/zero/1.0/", audio?.licenceUrl)
        assertEquals("https://commons.wikimedia.org/wiki/File:LL-Q5146_(por)-MedK1-saudade.wav", audio?.sourceUrl)
        assertEquals(true, audio?.modified)
        assertNull(withoutClip.audio)
    }

    private val english get() = words.first { it.id == "ubuntu-zul" }

    @Test
    fun `recording wins over the English voice`() {
        assertEquals(Voice.Recording(withClip.audio!!), PronunciationChooser.choose(withClip, bundled::contains))
    }

    @Test
    fun `English voice says the English spelling when there is no clip or it is not bundled`() {
        assertEquals(Voice.English("ubuntu"), PronunciationChooser.choose(english, bundled::contains))
        assertEquals(Voice.English("saudade"), PronunciationChooser.choose(withClip) { false })
    }

    @Test
    fun `no voice for a word with no clip that is not used in English`() {
        assertNull(PronunciationChooser.choose(withoutClip, bundled::contains))
    }
}
