package com.code7.wordoftheworld.notify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

@Composable
actual fun rememberNotificationAccess(): NotificationAccess {
    val access = remember { IosNotificationAccess() }
    LaunchedEffect(access) { access.refresh() }
    return access
}

/** iOS always asks the user once; [isGranted] reflects the last known authorization. */
private class IosNotificationAccess : NotificationAccess {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private var granted = false

    override fun isRequired(): Boolean = true

    override fun isGranted(): Boolean = granted

    override suspend fun request(): Boolean {
        granted =
            suspendCancellableCoroutine { continuation ->
                center.requestAuthorizationWithOptions(
                    UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
                ) { ok, _ -> continuation.resume(ok) }
            }
        return granted
    }

    suspend fun refresh() {
        granted =
            suspendCancellableCoroutine { continuation ->
                center.getNotificationSettingsWithCompletionHandler { settings ->
                    val status = settings?.authorizationStatus
                    continuation.resume(
                        status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional,
                    )
                }
            }
    }
}
