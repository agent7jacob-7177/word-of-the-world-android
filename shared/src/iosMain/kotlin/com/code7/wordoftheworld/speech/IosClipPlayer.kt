package com.code7.wordoftheworld.speech

import com.code7.wordoftheworld.resources.Res
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL

/**
 * Plays the bundled clips (`files/audio/`) with `AVAudioPlayer`. Pack metadata names `.ogg` (Opus, used on
 * Android); iOS bundles AAC `.m4a` copies in `iosMain/composeResources/files/audio/` because `AVAudioPlayer`
 * cannot prepare `.ogg` Opus files. A clip counts as available only if its iOS file is bundled and
 * AVFoundation can prepare it; otherwise the word page falls back to text-to-speech.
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
            .URLWithString(Res.getUri("files/${iosAssetPath(file)}"))
            ?.takeIf { url -> url.path?.let { NSFileManager.defaultManager.fileExistsAtPath(it) } == true }
            ?.let { url -> runCatching { AVAudioPlayer(contentsOfURL = url, error = null) }.getOrNull() }
            ?.takeIf { it.prepareToPlay() }

    internal companion object {
        fun iosAssetPath(file: String): String = if (file.endsWith(".ogg")) "${file.removeSuffix(".ogg")}.m4a" else file
    }
}
