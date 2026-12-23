package com.code7.wordoftheworld.speech

import com.code7.wordoftheworld.resources.Res
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL

/**
 * Plays the bundled clips (`files/audio/`) with `AVAudioPlayer`. A clip counts as available only if the
 * file is bundled and AVFoundation can open it; otherwise the word page falls back to text-to-speech.
 */
@OptIn(ExperimentalForeignApi::class)
class IosClipPlayer : ClipPlayer {
    private val playable = mutableMapOf<String, Boolean>()
    private var player: AVAudioPlayer? = null

    override fun has(file: String): Boolean = playable.getOrPut(file) { open(file) != null }

    override fun play(file: String) {
        release()
        player = open(file)?.also { it.play() }
    }

    override val speaking: Boolean
        get() = player?.isPlaying() == true

    override fun release() {
        player?.stop()
        player = null
    }

    private fun open(file: String): AVAudioPlayer? =
        NSURL
            .URLWithString(Res.getUri("files/$file"))
            ?.takeIf { url -> url.path?.let { NSFileManager.defaultManager.fileExistsAtPath(it) } == true }
            ?.let { url -> runCatching { AVAudioPlayer(contentsOfURL = url, error = null) }.getOrNull() }
            ?.takeIf { it.prepareToPlay() }
}
