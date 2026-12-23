package com.code7.wordoftheworld.ui.feedback

/** What a vibration feels like (docs/TOUCH_FEEDBACK.md). */
enum class VibrationKind { LIGHT, SOFT, FIRM }

/** [count] pulses of [kind], [gapMillis] apart. */
enum class Vibration(
    val kind: VibrationKind,
    val count: Int = 1,
    val gapMillis: Long = 0,
) {
    LIGHT(VibrationKind.LIGHT),
    SOFT(VibrationKind.SOFT),
    FIRM(VibrationKind.FIRM),
    TWO_LIGHT(VibrationKind.LIGHT, count = 2, gapMillis = 90),
    THREE_LIGHT(VibrationKind.LIGHT, count = 3, gapMillis = 120),
}

/** What the user did that the app answers with a sound and a vibration (the table in docs/TOUCH_FEEDBACK.md). */
enum class FeedbackEvent(
    /** The file in [SOUND_DIR]. */
    val soundFile: String,
    val vibration: Vibration,
) {
    /** A section of the word page or a row of Explore passed, or a point was counted on the results. */
    TICK("tick.wav", Vibration.LIGHT),
    SELECT("select.wav", Vibration.LIGHT),
    QUIZ_READY("ready.wav", Vibration.TWO_LIGHT),
    RIGHT("right.wav", Vibration.TWO_LIGHT),
    WRONG("wrong.wav", Vibration.SOFT),
    TILE_PICKED("pick.wav", Vibration.LIGHT),
    TILE_PLACED("drop.wav", Vibration.SOFT),
    SCORE_SHOWN("done.wav", Vibration.SOFT),
    PERFECT("perfect.wav", Vibration.THREE_LIGHT),
    STAMP("stamp.wav", Vibration.FIRM),
    WORD_OPENED("open.wav", Vibration.LIGHT),
    WORD_LOCKED("locked.wav", Vibration.LIGHT),
    ;

    companion object {
        /** The folder of the sound files, as a Compose resource path. */
        const val SOUND_DIR = "files/sounds"

        /** Every distinct sound file. */
        val soundFiles: List<String> = entries.map { it.soundFile }.distinct()
    }
}
