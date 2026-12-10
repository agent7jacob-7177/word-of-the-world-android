package com.code7.wordoftheworld.ui.intro

/** Timings of the one-off entrance, in milliseconds from when the screen appears. */
internal object IntroTimeline {
    const val LETTERS_START_MS = 400
    const val LETTER_STEP_MS = 50
    const val LETTER_MS = 500
    const val TAGLINE_START_MS = 1_800
    const val TAGLINE_MS = 600
    const val END_MS = TAGLINE_START_MS + TAGLINE_MS

    /** Progress (0..1) at [timeMs] of a step that starts at [startMs] and lasts [durationMs]. */
    fun progress(
        timeMs: Float,
        startMs: Int,
        durationMs: Int,
    ): Float = ((timeMs - startMs) / durationMs).coerceIn(0f, 1f)
}
