package com.code7.wordoftheworld.notify

import androidx.compose.runtime.Composable

/** Whether the app may post the daily word notification, and asking for it. */
interface NotificationAccess {
    /** True when the platform asks the user before an app may notify. */
    fun isRequired(): Boolean

    fun isGranted(): Boolean

    /** Asks the user where the platform allows it; true if notifications are now allowed. */
    suspend fun request(): Boolean

    /** Opens the system page where the user can allow notifications for this app. */
    fun openSettings() {}
}

@Composable
expect fun rememberNotificationAccess(): NotificationAccess
