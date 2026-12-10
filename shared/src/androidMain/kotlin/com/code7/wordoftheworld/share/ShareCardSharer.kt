package com.code7.wordoftheworld.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.share_text_fmt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import java.io.File
import java.io.IOException

/** Renders a word card, writes it as a PNG to the cache and opens the system share sheet. */
class ShareCardSharer(
    private val context: Context,
    private val renderDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** @throws IOException if the image cannot be written. */
    suspend fun share(word: Word) {
        val strings = ShareCardStrings.load()
        val text = getString(Res.string.share_text_fmt, word.word, word.meaning, word.language.name)
        val bitmap = withContext(renderDispatcher) { ShareCardRenderer(strings).render(word) }
        val uri = withContext(ioDispatcher) { writePng(word.id, bitmap) }
        context.startActivity(chooserIntent(text, uri))
    }

    private fun writePng(
        wordId: String,
        bitmap: Bitmap,
    ): Uri {
        val directory = File(context.cacheDir, DIRECTORY_NAME)
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Cannot create $directory")
        }
        // Word ids come from a downloadable pack, so never let one escape the share directory.
        val file = File(directory, "${wordId.replace(UNSAFE_FILE_NAME_CHARS, "_")}.png")
        file.outputStream().use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, stream)) {
                throw IOException("Cannot encode $file")
            }
        }
        bitmap.recycle()
        return FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
    }

    private fun chooserIntent(
        text: String,
        uri: Uri,
    ): Intent {
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = MIME_TYPE
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text)
                // ClipData carries the read grant through the chooser and lets it show a preview.
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        return Intent.createChooser(send, null).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!context.isActivityContext()) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun Context.isActivityContext(): Boolean =
        generateSequence(this) { (it as? ContextWrapper)?.baseContext }.any { it is Activity }

    private companion object {
        const val DIRECTORY_NAME = "share"
        const val AUTHORITY_SUFFIX = ".share"
        const val MIME_TYPE = "image/png"
        const val PNG_QUALITY = 100
        val UNSAFE_FILE_NAME_CHARS = Regex("[^A-Za-z0-9_-]")
    }
}
