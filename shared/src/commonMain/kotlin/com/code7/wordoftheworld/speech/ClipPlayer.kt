package com.code7.wordoftheworld.speech

/** Plays pronunciation clips bundled with the app. The app never downloads audio. */
interface ClipPlayer {
    /** True when [file] (relative to the bundled files, e.g. `audio/x.ogg`) is bundled with this build. */
    fun has(file: String): Boolean

    fun play(file: String)

    /** True while a clip is playing, and while it is being prepared. */
    val speaking: Boolean get() = false

    fun release()

    /** For screens and tests without bundled audio. */
    object None : ClipPlayer {
        override fun has(file: String): Boolean = false

        override fun play(file: String) = Unit

        override fun release() = Unit
    }
}
