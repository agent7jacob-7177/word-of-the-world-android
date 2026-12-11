package com.code7.wordoftheworld.ui.word

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.a11y_favorite_off
import com.code7.wordoftheworld.resources.a11y_favorite_on
import com.code7.wordoftheworld.resources.add_favorite
import com.code7.wordoftheworld.resources.remove_favorite
import com.code7.wordoftheworld.resources.share
import com.code7.wordoftheworld.ui.res.stringResource

private object Heart {
    const val BEAT_MS = 700
    const val PEAK = 1.3f
    const val PEAK_AT_MS = 210
    const val DIP = 0.95f
    const val DIP_AT_MS = 420
    const val BUTTON_ALPHA = 0.18f
}

/** Translucent round button used on top of the continent gradients. */
@Composable
internal fun HeroIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = Color.White.copy(alpha = Heart.BUTTON_ALPHA),
                contentColor = Color.White,
            ),
        shape = CircleShape,
    ) {
        Icon(icon, description, iconModifier)
    }
}

/** Beats once each time the word turns into a favourite (not when it is already one on opening). */
@Composable
internal fun FavoriteButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
) {
    val reduceMotion = rememberReduceMotion()
    val scale = remember { Animatable(1f) }
    var wasFavorite by remember { mutableStateOf(isFavorite) }
    LaunchedEffect(isFavorite) {
        val becameFavorite = isFavorite && !wasFavorite
        wasFavorite = isFavorite
        if (becameFavorite && !reduceMotion) {
            scale.animateTo(
                1f,
                keyframes {
                    durationMillis = Heart.BEAT_MS
                    Heart.PEAK at Heart.PEAK_AT_MS using FastOutSlowInEasing
                    Heart.DIP at Heart.DIP_AT_MS
                },
            )
        }
    }
    val state = stringResource(if (isFavorite) Res.string.a11y_favorite_on else Res.string.a11y_favorite_off)
    HeroIconButton(
        icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
        description = stringResource(if (isFavorite) Res.string.remove_favorite else Res.string.add_favorite),
        onClick = onToggleFavorite,
        modifier = Modifier.testTag("word-favorite").semantics { stateDescription = state },
        iconModifier =
            Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
    )
}

@Composable
internal fun ShareButton(onShare: () -> Unit) {
    HeroIconButton(Icons.Filled.Share, stringResource(Res.string.share), onShare, Modifier.testTag("word-share"))
}
