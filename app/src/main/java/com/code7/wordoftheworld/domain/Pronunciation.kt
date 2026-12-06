package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Audio
import com.code7.wordoftheworld.data.pack.Word

/** How a word is said aloud. */
sealed interface Voice {
    /** A native speaker's recording bundled with the app, with its credit. */
    data class Recording(
        val audio: Audio,
    ) : Voice

    /**
     * The device's English text-to-speech voice saying [text], the word as English spells it (task 553). The English
     * voice comes with every phone, so nothing needs downloading.
     */
    data class English(
        val text: String,
    ) : Voice
}

object PronunciationChooser {
    /**
     * The bundled recording when the word names one and the APK contains it ([hasClip]); otherwise the English voice
     * when the word is used in English; otherwise null, and the word has no Listen button (task 553).
     */
    fun choose(
        word: Word,
        hasClip: (String) -> Boolean,
    ): Voice? {
        val clip = word.audio?.takeIf { hasClip(it.file) }
        return when {
            clip != null -> Voice.Recording(clip)
            word.english != null -> Voice.English(word.english.word)
            else -> null
        }
    }
}
