package com.code7.wordoftheworld

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
}
