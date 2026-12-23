package com.code7.wordoftheworld.ui.feedback

import com.code7.wordoftheworld.resources.Res
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FeedbackEventTest {
    @Test
    fun `every event has its own bundled wav`() =
        runTest {
            FeedbackEvent.entries.forEach { event ->
                val bytes = Res.readBytes("${FeedbackEvent.SOUND_DIR}/${event.soundFile}")
                assertEquals(event.name, "RIFF", bytes.decodeToString(endIndex = 4))
            }
            assertEquals(FeedbackEvent.entries.size, FeedbackEvent.entries.distinctBy { it.soundFile }.size)
        }
}
