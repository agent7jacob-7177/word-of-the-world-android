package com.code7.wordoftheworld.share

import androidx.compose.runtime.Composable
import com.code7.wordoftheworld.data.pack.Word

/** Returns an action that shares a word as an image card from the current composition. */
@Composable
expect fun rememberShareAction(): (Word) -> Unit
