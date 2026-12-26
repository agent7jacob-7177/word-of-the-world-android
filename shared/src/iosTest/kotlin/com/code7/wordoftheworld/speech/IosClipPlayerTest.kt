package com.code7.wordoftheworld.speech

import com.code7.wordoftheworld.resources.Res
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IosClipPlayerTest {
    @Test
    fun mapsOggToM4aForIos() {
        assertEquals("audio/kefi-ell.m4a", IosClipPlayer.iosAssetPath("audio/kefi-ell.ogg"))
        assertEquals("audio/kefi-ell.m4a", IosClipPlayer.iosAssetPath("audio/kefi-ell.m4a"))
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    @Test
    fun kefiClipLoadsInRealPlayer() {
        val clip = "audio/kefi-ell.ogg"
        val iosPath = IosClipPlayer.iosAssetPath(clip)
        val url = NSURL.URLWithString(Res.getUri("files/$iosPath"))
        val exists = url?.path?.let { NSFileManager.defaultManager.fileExistsAtPath(it) } == true
        assertTrue(exists, "Expected bundled iOS clip at files/$iosPath")

        var playerDuration = 0.0
        var playerError: String? = null
        var prepared = false
        var audioFileLength = 0L
        var audioFileError: String? = null

        memScoped {
            val err = alloc<ObjCObjectVar<NSError?>>()
            val player = AVAudioPlayer(contentsOfURL = url!!, error = err.ptr)
            playerError = err.value?.localizedDescription
            playerDuration = player.duration
            prepared = player.prepareToPlay()
        }
        memScoped {
            val err = alloc<ObjCObjectVar<NSError?>>()
            val audioFile = AVAudioFile(forReading = url!!, error = err.ptr)
            audioFileError = err.value?.localizedDescription
            audioFileLength = audioFile.length
        }

        assertNull(playerError, "AVAudioPlayer error for $iosPath: $playerError")
        assertNull(audioFileError, "AVAudioFile error for $iosPath: $audioFileError")
        assertTrue(playerDuration > 0.0, "Expected positive duration for $iosPath, got $playerDuration")
        assertTrue(audioFileLength > 0L, "Expected positive frame length for $iosPath, got $audioFileLength")

        // Unbooted `simctl spawn` test runs have no audio output server so prepareToPlay() returns false;
        // on a booted simulator or real device prepareToPlay() returns true and IosClipPlayer.has() must match.
        val hasClip = IosClipPlayer().has(clip)
        println(
            "IosClipPlayerTest: clip=$clip iosPath=$iosPath duration=$playerDuration " +
                "frames=$audioFileLength prepared=$prepared hasClip=$hasClip",
        )
        assertEquals(prepared, hasClip)
    }
}
