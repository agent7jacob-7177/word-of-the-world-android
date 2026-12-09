package com.code7.wordoftheworld.notify

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.MainActivity
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.domain.DailyWordSelector
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import kotlin.time.Clock

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class DailyWordWorkerTest {
    private val app: WotwApp = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)

    private fun useBundledPack(source: PackSource) {
        // A pack cached by an earlier test (or the app's own start-up load) would win over the
        // fixture, so start from no cache and load before the worker runs (task 377).
        File(app.filesDir, "pack-cache.json").delete()
        app.container = AppContainer(app, source)
        runBlocking { app.container.packRepository.load() }
    }

    private fun fixtureText() = checkNotNull(javaClass.getResource("/pack-fixture.json")).readText()

    private val fixtureJson = Json { ignoreUnknownKeys = true }

    private fun useFixturePack() = useBundledPack { fixtureText() }

    private fun runWorker(): ListenableWorker.Result =
        runBlocking { TestListenableWorkerBuilder<DailyWordWorker>(app).build().doWork() }

    @Test
    fun postsTodaysWordWhenPermissionGranted() {
        useFixturePack()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertEquals(ListenableWorker.Result.success(), runWorker())

        // Expected word from the fixture itself: the container's pack can be swapped by the app's own
        // start-up load in a full test run, which made this test fail in CI (task 377).
        val pack = fixtureJson.decodeFromString(Pack.serializer(), fixtureText())
        val word = DailyWordSelector.wordFor(pack, Clock.System.todayIn(TimeZone.currentSystemDefault()))
        val notification = shadowOf(manager).allNotifications.single()
        assertEquals("Today's word: ${word.word}", notification.extras.getString("android.title"))
        assertEquals("${word.meaning} · ${word.language.name}", notification.extras.getString("android.text"))
        assertEquals(
            NotificationManager.IMPORTANCE_DEFAULT,
            manager.getNotificationChannel(DailyWordWorker.CHANNEL_ID).importance,
        )
        val tap = shadowOf(notification.contentIntent)
        assertEquals(MainActivity::class.java.name, tap.savedIntent.component?.className)
        assertTrue(tap.flags and PendingIntent.FLAG_IMMUTABLE != 0)
    }

    @Test
    fun postsNothingWithoutPermission() {
        useFixturePack()
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertEquals(ListenableWorker.Result.success(), runWorker())

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun succeedsWhenPackIsMissing() {
        useBundledPack { throw IOException("no bundled pack") }
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertEquals(ListenableWorker.Result.success(), runWorker())

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }
}
