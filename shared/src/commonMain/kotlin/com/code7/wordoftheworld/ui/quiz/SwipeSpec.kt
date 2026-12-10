package com.code7.wordoftheworld.ui.quiz

internal object SwipeSpec {
    const val SWIPE_CARD_TAG = "quiz_swipe_card"

    /** Share of the card width a drag must cover to count as an answer. */
    const val SWIPE_THRESHOLD = 0.3f

    /** Where the answered card comes to rest, as a share of its width. */
    const val SETTLED_OFFSET = 0.05f
    const val SETTLED_DEGREES = 5f
    const val BACK_SCALE = 0.92f
    const val STAMP_DEGREES = 14f
}
