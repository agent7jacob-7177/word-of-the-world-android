package com.code7.wordoftheworld.ui.feedback

import androidx.compose.runtime.staticCompositionLocalOf

/** Sound and vibration for what the user does. Screens call it, ViewModels never do. */
fun interface TouchFeedback {
    fun play(event: FeedbackEvent)

    companion object {
        /** Does nothing: the default, for tests and previews. */
        val None = TouchFeedback { }
    }
}

val LocalTouchFeedback = staticCompositionLocalOf { TouchFeedback.None }
