package com.code7.wordoftheworld.notify

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    return remember(context) { AndroidNotificationAccess(context) }
}

private class AndroidNotificationAccess(
    private val context: Context,
) : NotificationAccess {
    override fun isRequired(): Boolean = NotificationPermission.isRequired(context)

    override fun isGranted(): Boolean = NotificationPermission.isGranted(context)

    // Re-checks the grant; the app does not show the runtime prompt itself (unchanged Android behaviour).
    override suspend fun request(): Boolean = NotificationPermission.isGranted(context)
}
