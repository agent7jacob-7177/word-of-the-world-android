package com.code7.wordoftheworld.share

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.code7.wordoftheworld.data.pack.Word
import kotlinx.coroutines.launch
import java.io.IOException

private object ShareLog {
    const val TAG = "ShareCard"
}

/** Returns an action that shares a word as an image card from the current composition. */
@Composable
fun rememberShareAction(): (Word) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, scope) {
        val sharer = ShareCardSharer(context)
        val action: (Word) -> Unit = { word ->
            scope.launch {
                try {
                    sharer.share(word)
                } catch (e: IOException) {
                    Log.w(ShareLog.TAG, "Could not share ${word.id}", e)
                }
            }
        }
        action
    }
}
