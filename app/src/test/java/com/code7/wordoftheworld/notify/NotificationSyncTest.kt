package com.code7.wordoftheworld.notify

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSyncTest {
    @Test
    fun followsSettingsAndSkipsRepeats() =
        runTest {
            val enabled = MutableStateFlow(false)
            val time = MutableStateFlow(LocalTime.of(8, 0))
            val calls = mutableListOf<String>()
            val job =
                NotificationSync(enabled, time, { calls += "schedule $it" }, { calls += "cancel" })
                    .start(CoroutineScope(UnconfinedTestDispatcher(testScheduler)))

            time.value = LocalTime.of(9, 0) // still disabled: no second cancel
            enabled.value = true
            time.value = LocalTime.of(10, 30)
            enabled.value = false
            job.cancel()

            assertEquals(listOf("cancel", "schedule 09:00", "schedule 10:30", "cancel"), calls)
        }
}
