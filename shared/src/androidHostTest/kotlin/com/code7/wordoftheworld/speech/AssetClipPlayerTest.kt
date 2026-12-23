package com.code7.wordoftheworld.speech

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The clips moved into the Compose resources; the player must still find them among the APK assets. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AssetClipPlayerTest {
    private val player = AssetClipPlayer(ApplicationProvider.getApplicationContext())

    @Test
    fun findsBundledClips() {
        assertTrue(player.has("audio/saudade-por.ogg"))
    }

    @Test
    fun missingClipIsNotBundled() {
        assertFalse(player.has("audio/not-a-word.ogg"))
    }

    @Test
    fun speakingIsFalseWithoutAClipAndAfterRelease() {
        assertFalse(player.speaking)
        player.play("audio/not-a-word.ogg")
        assertFalse(player.speaking)
        player.release()
        assertFalse(player.speaking)
    }
}
