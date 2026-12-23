package com.code7.wordoftheworld.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import java.io.IOException

/**
 * [ClipPlayer] for the bundled `files/audio/` resources, which Compose Multiplatform packages as APK assets
 * (Ogg Opus, stored uncompressed so it can be opened as a file descriptor).
 */
class AssetClipPlayer(
    context: Context,
) : ClipPlayer {
    private val assets = context.applicationContext.assets
    private val bundled: Set<String> by lazy {
        assets.list("$FILES_ROOT/$DIR").orEmpty().mapTo(HashSet()) { "$DIR/$it" }
    }
    private var player: MediaPlayer? = null

    override fun has(file: String): Boolean = file in bundled

    @Synchronized
    override fun play(file: String) {
        if (!has(file)) return
        release()
        try {
            assets.openFd("$FILES_ROOT/$file").use { fd ->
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

    override val speaking: Boolean
        @Synchronized get() = player != null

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

        /**
         * Where Compose Multiplatform packages `composeResources/files` in the APK (`packageOfResClass` in
         * shared/build.gradle.kts); AssetClipPlayerTest checks it.
         */
        const val FILES_ROOT = "composeResources/com.code7.wordoftheworld.resources/files"
        const val TAG = "AssetClipPlayer"
    }
}
