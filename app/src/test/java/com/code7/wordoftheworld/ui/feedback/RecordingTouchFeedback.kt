package com.code7.wordoftheworld.ui.feedback

/** Remembers what was played, in order. Provide it through [LocalTouchFeedback] in a screen test. */
class RecordingTouchFeedback : TouchFeedback {
    val played = mutableListOf<FeedbackEvent>()

    override fun play(event: FeedbackEvent) {
        played += event
    }
}
