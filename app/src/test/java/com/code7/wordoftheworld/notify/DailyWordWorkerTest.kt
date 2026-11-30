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
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.domain.DailyWordSelector
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class DailyWordWorkerTest {
    private val app: WotwApp = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)

    private fun useBundledPack(source: PackSource) {
        app.container = AppContainer(app, source)
    }

    private fun useFixturePack() =
        useBundledPack { checkNotNull(javaClass.getResource("/pack-fixture.json")).readText() }

    private fun runWorker(): ListenableWorker.Result =
        runBlocking { TestListenableWorkerBuilder<DailyWordWorker>(app).build().doWork() }

    @Test
    fun postsTodaysWordWhenPermissionGranted() {
        useFixturePack()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertEquals(ListenableWorker.Result.success(), runWorker())

        val pack = checkNotNull(app.container.packRepository.pack.value)
        val word = DailyWordSelector.wordFor(pack, LocalDate.now())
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
