package com.code7.wordoftheworld.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Widest a screen's content gets on tablets and iPads. Phones in portrait are narrower than all of these. */
internal object ContentWidth {
    /** Grids and screens built around a map. */
    val Wide = 840.dp

    /** Text, forms and lists of single rows. */
    val Reading = 640.dp

    /** A lone column of full-width buttons. */
    val Narrow = 480.dp
}

/** Takes the whole width up to [max]; in anything wider the content is centred at [max]. */
internal fun Modifier.contentWidth(max: Dp): Modifier =
    fillMaxWidth()
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = max)
        .fillMaxWidth()
