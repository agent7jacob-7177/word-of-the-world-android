package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Audio
import com.code7.wordoftheworld.data.pack.Word

/** How a word is said aloud. */
sealed interface Voice {
    /** A native speaker's recording bundled with the app, with its credit. */
    data class Recording(
        val audio: Audio,
    ) : Voice

    /** The device's text-to-speech engine. */
    data object Synthetic : Voice

    /** Nothing on this phone can say the word; the Listen button explains how to add a voice. */
    data object Missing : Voice
}

object PronunciationChooser {
    /**
     * The bundled recording when the word names one and the APK contains it ([hasClip]); otherwise the device voice
     * when [ttsAvailable]; otherwise [Voice.Missing]. A recording never depends on the speech engine.
     */
    fun choose(
        word: Word,
        hasClip: (String) -> Boolean,
        ttsAvailable: () -> Boolean,
    ): Voice {
        val clip = word.audio?.takeIf { hasClip(it.file) }
        return when {
            clip != null -> Voice.Recording(clip)
            ttsAvailable() -> Voice.Synthetic
            else -> Voice.Missing
        }
    }
}
