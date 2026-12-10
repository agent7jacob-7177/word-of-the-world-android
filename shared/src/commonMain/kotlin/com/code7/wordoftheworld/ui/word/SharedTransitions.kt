package com.code7.wordoftheworld.ui.word

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import com.code7.wordoftheworld.platform.rememberReduceMotion

/** Set by the nav host's `SharedTransitionLayout`; null outside of it (previews, tests). */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** Set per navigation destination that takes part in the word card → word page transition. */
val LocalWordTransitionVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Both ends of the transition use this key. */
fun wordSharedKey(wordId: String): String = "word-$wordId"

/** Lets the content of a navigation destination use [wordSharedBounds]. */
@Composable
fun ProvideWordTransitionScope(
    scope: AnimatedVisibilityScope,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalWordTransitionVisibilityScope provides scope, content = content)
}

/**
 * `sharedBounds` with the key of [wordId], so an Explore card grows into the word page hero.
 * Does nothing outside the nav host or when animations are off.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.wordSharedBounds(wordId: String): Modifier {
    val transition = LocalSharedTransitionScope.current
    val visibility = LocalWordTransitionVisibilityScope.current
    if (transition == null || visibility == null || rememberReduceMotion()) return this
    return with(transition) {
        this@wordSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(wordSharedKey(wordId)),
            animatedVisibilityScope = visibility,
        )
    }
}
