package com.code7.wordoftheworld.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import java.io.IOException

/** Plays pronunciation clips bundled in the APK. The app never downloads audio. */
interface ClipPlayer {
    /** True when [file] (relative to the assets, e.g. `audio/x.ogg`) is in this APK. */
    fun has(file: String): Boolean

    fun play(file: String)

    fun release()

    /** For screens and tests without bundled audio. */
    object None : ClipPlayer {
        override fun has(file: String): Boolean = false

        override fun play(file: String) = Unit

        override fun release() = Unit
    }
}

/** [ClipPlayer] for `assets/audio/` (Ogg Opus, stored uncompressed so it can be opened as a file descriptor). */
class AssetClipPlayer(
    context: Context,
) : ClipPlayer {
    private val assets = context.applicationContext.assets
    private val bundled: Set<String> by lazy {
        assets.list(DIR).orEmpty().mapTo(HashSet()) { "$DIR/$it" }
    }
    private var player: MediaPlayer? = null

    override fun has(file: String): Boolean = file in bundled

    @Synchronized
    override fun play(file: String) {
        if (!has(file)) return
        release()
        try {
            assets.openFd(file).use { fd ->
                player =
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes
                                .Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build(),
                        )
                        setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                        setOnPreparedListener { it.start() }
                        setOnCompletionListener { finished(it) }
                        setOnErrorListener { mp, _, _ ->
                            finished(mp)
                            true
                        }
                        prepareAsync()
                    }
            }
        } catch (e: IOException) {
            Log.w(TAG, "cannot play $file", e)
            release()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "cannot play $file", e)
            release()
        }
    }

    @Synchronized
    private fun finished(mp: MediaPlayer) {
        mp.release()
        if (player === mp) player = null
    }

    @Synchronized
    override fun release() {
        player?.release()
        player = null
    }

    private companion object {
        const val DIR = "audio"
        const val TAG = "AssetClipPlayer"
    }
}
