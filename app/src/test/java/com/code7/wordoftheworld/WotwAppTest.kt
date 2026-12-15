package com.code7.wordoftheworld

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.isActive
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Task 1280: Robolectric creates a WotwApp for every test and ends each test with onTerminate. The settings
 * DataStore is one per process, so a settings collector left running keeps its app's container and decoded
 * pack for the rest of the test run (331 of them, 1.27 GB, had the unit-test heap at its 3 GB limit).
 */
@RunWith(AndroidJUnit4::class)
class WotwAppTest {
    @Test
    fun onTerminateStopsTheAppsBackgroundWork() {
        val app = ApplicationProvider.getApplicationContext<WotwApp>()
        assertTrue(app.applicationScope.isActive)

        app.onTerminate()

        assertFalse(app.applicationScope.isActive)
    }
}
