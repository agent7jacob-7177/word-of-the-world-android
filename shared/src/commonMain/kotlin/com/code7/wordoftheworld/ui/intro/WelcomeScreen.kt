package com.code7.wordoftheworld.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.LightStatusBarIcons
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.intro_start
import com.code7.wordoftheworld.resources.intro_tagline
import com.code7.wordoftheworld.resources.intro_title
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.res.stringResource

private object Welcome {
    const val POP_DELAY_MS = 100
    const val POP_MS = 800
    const val POP_START_SCALE = 0.4f
    const val TAGLINE_ALPHA = 0.8f
    const val BUTTON_ENTRANCE_INDEX = 20
    const val LIGHT_LUMINANCE = 0.5f
}

/** First-launch welcome: a turning globe with orbiting words, the app name and a button into the app. */
@Composable
fun WelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val time = remember { Animatable(if (reduceMotion) IntroTimeline.END_MS.toFloat() else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            time.snapTo(IntroTimeline.END_MS.toFloat())
        } else {
            time.animateTo(IntroTimeline.END_MS.toFloat(), tween(IntroTimeline.END_MS, easing = LinearEasing))
        }
    }

    // The background stays deep in both themes: in a dark scheme inverseSurface is light, so use dark roles there.
    val scheme = MaterialTheme.colorScheme
    val isDarkScheme = scheme.inverseSurface.luminance() > Welcome.LIGHT_LUMINANCE
    val top = if (isDarkScheme) scheme.surface else scheme.inverseSurface
    val bottom = if (isDarkScheme) scheme.primaryContainer else scheme.primary

    LightStatusBarIcons()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .contentWidth(ContentWidth.Narrow),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Scrolls on short screens (landscape, large fonts); the button below always stays in view.
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            OrbitingGlobe(reduceMotion = reduceMotion, chipTextColor = top)
            IntroTitle(
                title = stringResource(Res.string.intro_title),
                timeMs = { time.value },
                modifier = Modifier.padding(top = 46.dp),
            )
            Tagline(timeMs = { time.value })
        }
        StartButton(onClick = onStart, textColor = top)
    }
}

@Composable
private fun Tagline(timeMs: () -> Float) {
    Text(
        text = stringResource(Res.string.intro_tagline),
        color = Color.White.copy(alpha = Welcome.TAGLINE_ALPHA),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .padding(top = 8.dp)
                .graphicsLayer {
                    alpha =
                        IntroTimeline.progress(timeMs(), IntroTimeline.TAGLINE_START_MS, IntroTimeline.TAGLINE_MS)
                },
    )
}

@Composable
private fun StartButton(
    onClick: () -> Unit,
    textColor: Color,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = textColor),
        modifier =
            Modifier
                .staggeredEntrance(Welcome.BUTTON_ENTRANCE_INDEX)
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("welcome-start"),
    ) {
        Text(
            text = stringResource(Res.string.intro_start),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** The globe pops in inside its ring of words. The room above and below holds the ring, which is larger. */
@Composable
private fun OrbitingGlobe(
    reduceMotion: Boolean,
    chipTextColor: Color,
) {
    val pop = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            pop.snapTo(1f)
        } else {
            pop.animateTo(1f, tween(Welcome.POP_MS, delayMillis = Welcome.POP_DELAY_MS, easing = FastOutSlowInEasing))
        }
    }
    Box(Modifier.padding(top = 48.dp, bottom = 30.dp), contentAlignment = Alignment.Center) {
        IntroGlobe(
            reduceMotion = reduceMotion,
            modifier =
                Modifier.graphicsLayer {
                    alpha = pop.value
                    val scale = Welcome.POP_START_SCALE + (1f - Welcome.POP_START_SCALE) * pop.value
                    scaleX = scale
                    scaleY = scale
                },
        )
        IntroOrbit(
            reduceMotion = reduceMotion,
            chipTextColor = chipTextColor,
        )
    }
}
