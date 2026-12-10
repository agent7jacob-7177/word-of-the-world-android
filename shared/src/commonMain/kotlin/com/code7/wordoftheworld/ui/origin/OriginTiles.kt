package com.code7.wordoftheworld.ui.origin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.origin_parts_description
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.word.isolateRtlRuns
import kotlinx.coroutines.delay

private val TileSpacing = 8.dp

private object Pop {
    const val START_DELAY_MS = 500L
    const val STEP_MS = 300L
    const val START_SCALE = 0.4f
}

/** One tinted tile: a form (or a part of a compound form) and the language it comes from. */
internal data class FormTile(
    val form: String,
    val caption: String,
)

/** The forms of the word as tiles joined by "+", popping in one after the other. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OriginTiles(
    tiles: List<FormTile>,
    modifier: Modifier = Modifier,
) {
    var shown by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(Res.string.origin_parts_description, tiles.joinToString { it.form })
    FlowRow(
        // The timeline below reads the same forms in full, so the tiles are announced as one summary.
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(TileSpacing, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(TileSpacing),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        tiles.forEachIndexed { index, tile ->
            if (index == 0) {
                Tile(tile, Modifier.popIn(index, shown))
            } else {
                // The "+" and the tile after it wrap together, so a line never ends on a dangling "+".
                Row(
                    horizontalArrangement = Arrangement.spacedBy(TileSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "+",
                        Modifier.popIn(index, shown),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Tile(tile, Modifier.popIn(index, shown))
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        delay(Pop.START_DELAY_MS + Pop.STEP_MS * tiles.size)
        shown = true
    }
}

@Composable
private fun Modifier.popIn(
    index: Int,
    alreadyShown: Boolean,
): Modifier {
    val skip = rememberReduceMotion() || alreadyShown
    val progress = remember { Animatable(if (skip) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(Pop.START_DELAY_MS + Pop.STEP_MS * index)
            progress.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        val scale = Pop.START_SCALE + (1f - Pop.START_SCALE) * progress.value
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun Tile(
    tile: FormTile,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .widthIn(min = 84.dp, max = 220.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            isolateRtlRuns(tile.form),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center,
        )
        Text(
            tile.caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center,
        )
    }
}
