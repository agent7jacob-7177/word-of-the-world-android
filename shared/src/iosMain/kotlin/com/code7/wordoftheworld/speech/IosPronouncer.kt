package com.code7.wordoftheworld.speech

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance

/** [Pronouncer] backed by `AVSpeechSynthesizer`, which is ready as soon as it exists. */
class IosPronouncer : Pronouncer {
    private val synthesizer = AVSpeechSynthesizer()

    override val ready: StateFlow<Boolean> = MutableStateFlow(true)

    override val speaking: Boolean
        get() = synthesizer.isSpeaking()

    override fun isAvailable(iso6393: String): Boolean = voiceFor(iso6393) != null

    override fun speak(
        text: String,
        iso6393: String,
    ) {
        val voice = voiceFor(iso6393) ?: return
        if (synthesizer.isSpeaking()) synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        val utterance = AVSpeechUtterance(string = text)
        utterance.voice = voice
        synthesizer.speakUtterance(utterance)
    }

    override fun shutdown() {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }

    private fun voiceFor(iso6393: String): AVSpeechSynthesisVoice? =
        LanguageTags.bcp47For(iso6393)?.let { AVSpeechSynthesisVoice.voiceWithLanguage(it) }
}
