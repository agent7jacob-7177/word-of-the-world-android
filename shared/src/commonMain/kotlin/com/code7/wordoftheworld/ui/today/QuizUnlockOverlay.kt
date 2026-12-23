package com.code7.wordoftheworld.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.ui.word.WordSection
import kotlinx.coroutines.delay

private val SlideEasing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.15f)

/**
 * True once the user has scrolled to the Sources section or has had the word on screen for
 * [QuizUnlockTiming.DELAY_MS], whichever comes first. Stays true for [wordId].
 * [onSourcesReached] is called when it was the Sources section that unlocked the quiz.
 */
@Composable
internal fun rememberQuizUnlocked(
    wordId: String,
    listState: LazyListState,
    onSourcesReached: () -> Unit = {},
): Boolean {
    var unlocked by rememberSaveable(wordId) { mutableStateOf(false) }
    val sourcesReached by remember(listState) {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == WordSection.SOURCES.key }
        }
    }
    LaunchedEffect(sourcesReached) {
        if (sourcesReached && !unlocked) {
            unlocked = true
            onSourcesReached()
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(wordId, lifecycle) {
        // Time in the background does not count.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(QuizUnlockTiming.DELAY_MS)
            unlocked = true
        }
    }
    return unlocked
}

/** Slides [content] up from the bottom edge when it becomes [visible]. */
@Composable
internal fun SlideUp(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (rememberReduceMotion()) {
        if (visible) Box(modifier) { content() }
        return
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(tween(QuizUnlockTiming.SLIDE_MS, easing = SlideEasing)) { it } + fadeIn(),
    ) {
        content()
    }
}
