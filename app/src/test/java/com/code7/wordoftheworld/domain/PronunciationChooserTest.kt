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

    @Test
    fun `recording wins over the device voice and needs no speech engine`() {
        var askedTts = false
        val voice =
            PronunciationChooser.choose(withClip, bundled::contains) {
                askedTts = true
                false
            }
        assertEquals(Voice.Recording(withClip.audio!!), voice)
        assertEquals(false, askedTts)
    }

    @Test
    fun `device voice when there is no clip or it is not bundled`() {
        assertEquals(Voice.Synthetic, PronunciationChooser.choose(withoutClip, bundled::contains) { true })
        assertEquals(Voice.Synthetic, PronunciationChooser.choose(withClip, { false }) { true })
    }

    @Test
    fun `missing voice when neither is available`() {
        assertEquals(Voice.Missing, PronunciationChooser.choose(withoutClip, bundled::contains) { false })
        assertEquals(Voice.Missing, PronunciationChooser.choose(withClip, { false }) { false })
    }
}
