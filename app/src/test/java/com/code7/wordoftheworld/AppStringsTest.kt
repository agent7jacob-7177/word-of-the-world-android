package com.code7.wordoftheworld

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.app_name
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppStringsTest {
    @Test
    fun appName_matchesResource() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val appName = context.getString(R.string.app_name)
        assertEquals("Word of the World", appName)
    }

    @Test
    fun sharedAppName_matchesLauncherLabel() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val shared = runBlocking { getString(Res.string.app_name) }
        assertEquals(context.getString(R.string.app_name), shared)
    }
}
