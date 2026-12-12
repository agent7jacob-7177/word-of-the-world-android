package com.code7.wordoftheworld.notify

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CompletableDeferred

@Composable
actual fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    val access = remember(context) { AndroidNotificationAccess(context) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            access.onPermissionResult(granted)
        }
    access.launcher = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    return access
}

private class AndroidNotificationAccess(
    private val context: Context,
) : NotificationAccess {
    var launcher: (() -> Unit)? = null
    private var pending: CompletableDeferred<Boolean>? = null
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun isRequired(): Boolean = NotificationPermission.isRequired(context)

    // Runtime permission (API 33+) and the system-level switch (all supported APIs).
    override fun isGranted(): Boolean =
        NotificationPermission.isGranted(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    override suspend fun request(): Boolean =
        when {
            isGranted() -> {
                true
            }

            canPrompt() -> {
                val result = CompletableDeferred<Boolean>().also { pending = it }
                prefs.edit().putBoolean(KEY_ASKED, true).apply()
                launcher?.invoke()
                result.await() && isGranted()
            }

            else -> {
                openSettings()
                false
            }
        }

    private fun canPrompt(): Boolean {
        val activity = context.findActivity()
        return NotificationPermission.isRequired(context) &&
            !NotificationPermission.isGranted(context) &&
            launcher != null &&
            // After an earlier denial the system only shows the prompt while a rationale is due.
            (
                !prefs.getBoolean(KEY_ASKED, false) ||
                    (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, PERMISSION))
            )
    }

    fun onPermissionResult(granted: Boolean) {
        pending?.complete(granted)
        pending = null
    }

    override fun openSettings() {
        val intent =
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun Context.findActivity(): Activity? =
        generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

    private companion object {
        const val PREFS = "notification_permission"
        const val KEY_ASKED = "asked"
        const val PERMISSION = Manifest.permission.POST_NOTIFICATIONS
    }
}
