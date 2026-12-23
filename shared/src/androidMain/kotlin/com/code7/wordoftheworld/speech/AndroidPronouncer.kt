package com.code7.wordoftheworld.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * [Pronouncer] backed by the platform [TextToSpeech] engine. The engine is created on first use;
 * until it reports successful initialisation, no language is available and [speak] does nothing.
 */
class AndroidPronouncer(
    context: Context,
) : Pronouncer {
    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null

    @Volatile
    private var engineReady = false

    override val speaking: Boolean
        get() = engine?.takeIf { engineReady }?.isSpeaking == true

    override fun isAvailable(iso6393: String): Boolean {
        val locale = localeFor(iso6393)
        val tts = readyEngine()
        return locale != null && tts != null && tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE
    }

    override fun speak(
        text: String,
        iso6393: String,
    ) {
        val locale = localeFor(iso6393) ?: return
        val tts = readyEngine() ?: return
        if (tts.setLanguage(locale) >= TextToSpeech.LANG_AVAILABLE) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        }
    }

    private fun localeFor(iso6393: String): Locale? = LanguageTags.bcp47For(iso6393)?.let(Locale::forLanguageTag)

    private val readyState = kotlinx.coroutines.flow.MutableStateFlow(false)
    override val ready: kotlinx.coroutines.flow.StateFlow<Boolean> = readyState

    override fun warmUp() {
        readyEngine()
    }

    @Synchronized
    override fun shutdown() {
        engineReady = false
        readyState.value = false
        engine?.shutdown()
        engine = null
    }

    @Synchronized
    private fun readyEngine(): TextToSpeech? {
        if (engine == null) {
            engine =
                TextToSpeech(appContext) { status ->
                    engineReady = status == TextToSpeech.SUCCESS
                    readyState.value = engineReady
                }
        }
        return engine.takeIf { engineReady }
    }

    private companion object {
        const val UTTERANCE_ID = "wotw-pronunciation"
    }
}
