package com.code7.wordoftheworld.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Speaks words aloud. Languages are identified by their ISO 639-3 code. */
interface Pronouncer {
    /** Becomes true once the speech engine has initialised; UI should re-check [isAvailable] when it flips. */
    val ready: kotlinx.coroutines.flow.StateFlow<Boolean>

    /** Starts engine initialisation early (e.g. when a word screen opens). */
    fun warmUp() {}

    fun isAvailable(iso6393: String): Boolean

    fun speak(
        text: String,
        iso6393: String,
    )

    fun shutdown()
}

/** Maps ISO 639-3 codes to BCP-47 tags for languages Android TTS commonly supports. */
object LanguageTags {
    private val TAGS =
        mapOf(
            ENGLISH to "en",
            "jpn" to "ja",
            "zho" to "zh",
            "cmn" to "zh",
            "kor" to "ko",
            "hin" to "hi",
            "ben" to "bn",
            "tam" to "ta",
            "tel" to "te",
            "mar" to "mr",
            "guj" to "gu",
            "kan" to "kn",
            "mal" to "ml",
            "urd" to "ur",
            "ara" to "ar",
            "arb" to "ar",
            "heb" to "he",
            "pes" to "fa",
            "fas" to "fa",
            "tur" to "tr",
            "rus" to "ru",
            "ukr" to "uk",
            "pol" to "pl",
            "ces" to "cs",
            "slk" to "sk",
            "hun" to "hu",
            "ron" to "ro",
            "bul" to "bg",
            "hrv" to "hr",
            "hbs" to "hr",
            "srp" to "sr",
            "ell" to "el",
            "deu" to "de",
            "nld" to "nl",
            "dan" to "da",
            "swe" to "sv",
            "nob" to "nb",
            "nor" to "nb",
            "fin" to "fi",
            "est" to "et",
            "lav" to "lv",
            "lit" to "lt",
            "fra" to "fr",
            "spa" to "es",
            "por" to "pt",
            "ita" to "it",
            "cat" to "ca",
            "eus" to "eu",
            "glg" to "gl",
            "isl" to "is",
            "cym" to "cy",
            "gle" to "ga",
            "vie" to "vi",
            "tha" to "th",
            "ind" to "id",
            "msa" to "ms",
            "zsm" to "ms",
            "fil" to "fil",
            "tgl" to "fil",
            "swh" to "sw",
            "swa" to "sw",
            "zul" to "zu",
            "afr" to "af",
            "amh" to "am",
            "yor" to "yo",
            "hau" to "ha",
            "khm" to "km",
            "mya" to "my",
            "nep" to "ne",
            "sin" to "si",
            "kat" to "ka",
            "hye" to "hy",
            "kaz" to "kk",
            "uzb" to "uz",
            "mon" to "mn",
        )

    fun bcp47For(iso6393: String): String? = TAGS[iso6393]

    /** The English voice: words used in English are spoken with it (task 553). */
    const val ENGLISH = "eng"
}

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
