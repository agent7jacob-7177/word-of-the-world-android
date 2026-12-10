package com.code7.wordoftheworld.notify

import com.code7.wordoftheworld.platform.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalTime

/** Keeps the scheduled notification in line with the user's settings. */
class NotificationSync(
    private val enabled: Flow<Boolean>,
    private val time: Flow<LocalTime>,
    private val schedule: (LocalTime) -> Unit,
    private val cancel: () -> Unit,
) {
    /** [scope] should use a background dispatcher, because [schedule] may block. */
    fun start(scope: CoroutineScope): Job =
        combine(enabled, time) { isEnabled, at -> if (isEnabled) at else null }
            .distinctUntilChanged()
            .onEach { at -> apply(at) }
            .catch { AppLog.e(TAG, "Could not read notification settings", it) }
            .launchIn(scope)

    private fun apply(at: LocalTime?) {
        runCatching { if (at != null) schedule(at) else cancel() }
            .onFailure { AppLog.e(TAG, "Could not update the notification schedule", it) }
    }

    private companion object {
        const val TAG = "NotificationSync"
    }
}
