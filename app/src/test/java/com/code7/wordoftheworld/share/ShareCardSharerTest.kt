package com.code7.wordoftheworld.share

import android.app.Application
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.word.SampleKomorebi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCardSharerTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    // One test method: FileProvider caches its roots statically, but Robolectric moves cacheDir between tests.
    @Test
    fun shareWritesPngAndStartsChooser() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            ShareCardSharer(application, dispatcher, dispatcher).share(SampleKomorebi)

            val file = File(application.cacheDir, "share/${SampleKomorebi.id}.png")
            val image = BitmapFactory.decodeFile(file.path)
            assertEquals(ShareCardRenderer.WIDTH, image.width)
            assertEquals(ShareCardRenderer.HEIGHT, image.height)

            val chooser = shadowOf(application).nextStartedActivity
            assertEquals(Intent.ACTION_CHOOSER, chooser.action)
            val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)
            assertNotNull(send)
            checkNotNull(send)
            assertEquals(Intent.ACTION_SEND, send.action)
            assertEquals("image/png", send.type)
            val uri = checkNotNull(IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
            assertEquals("content", uri.scheme)
            assertEquals("${application.packageName}.share", uri.authority)
            assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            assertEquals(
                "${SampleKomorebi.word} — ${SampleKomorebi.meaning} " +
                    "(${SampleKomorebi.language.name}) #WordOfTheWorld",
                send.getStringExtra(Intent.EXTRA_TEXT),
            )
        }
}
