@file:Suppress("TooManyFunctions")

package com.code7.wordoftheworld.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.notify.NotificationPermission
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Locale

@Composable
@Suppress("LongMethod")
fun SettingsScreen(
    onNavigateUp: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel =
        viewModel(
            factory =
                settingsViewModelFactory(
                    (LocalContext.current.applicationContext as com.code7.wordoftheworld.WotwApp)
                        .container.settingsRepository,
                ),
        ),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val notificationTime by viewModel.notificationTime.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showTimePicker by remember { mutableIntStateOf(0) }

    val uriHandler = LocalUriHandler.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    if (onNavigateUp != null) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.a11y_settings_back),
                            )
                        }
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        SettingsScreenContent(
            themeMode = themeMode,
            notificationsEnabled = notificationsEnabled,
            notificationTime = notificationTime,
            context = context,
            coroutineScope = coroutineScope,
            viewModel = viewModel,
            innerPadding = innerPadding,
            uriHandler = uriHandler,
            onShowTimePicker = { showTimePicker = 1 },
        )
    }

    if (showTimePicker == 1) {
        TimePickerDialogWrapper(
            time = notificationTime,
            onDismiss = { showTimePicker = 0 },
            onTimeSelected = { time ->
                showTimePicker = 0
                viewModel.setNotificationTime(time)
            },
        )
    }
}

@Composable
@Suppress("LongMethod")
private fun SettingsScreenContent(
    themeMode: ThemeMode,
    notificationsEnabled: Boolean,
    notificationTime: LocalTime,
    context: android.content.Context,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    viewModel: SettingsViewModel,
    innerPadding: PaddingValues,
    uriHandler: UriHandler,
    onShowTimePicker: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.padding(innerPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { SectionHeader(stringResource(R.string.settings_appearance)) }
        item {
            ThemeModeRow(
                selected = themeMode,
                onSelect = { mode ->
                    viewModel.setThemeMode(mode)
                },
            )
        }

        item { Divider() }
        item { SectionHeader(stringResource(R.string.settings_notifications)) }

        item {
            NotificationPreferenceRow(
                enabled = notificationsEnabled,
                onToggle = {
                    if (NotificationPermission.isRequired(context)) {
                        if (!NotificationPermission.isGranted(context)) {
                            coroutineScope.launch {
                                val granted = requestNotificationPermission(context)
                                if (granted) {
                                    coroutineScope.launch { viewModel.setNotificationsEnabled(true) }
                                }
                            }
                        } else {
                            coroutineScope.launch {
                                viewModel.setNotificationsEnabled(!notificationsEnabled)
                            }
                        }
                    } else {
                        coroutineScope.launch {
                            viewModel.setNotificationsEnabled(!notificationsEnabled)
                        }
                    }
                },
            )
        }

        item {
            TimePreferenceRow(
                time = notificationTime,
                onOpenPicker = onShowTimePicker,
            )
        }

        item { Divider() }
        item { SectionHeader(stringResource(R.string.settings_about)) }

        item { VersionPreferenceRow() }
        item {
            UriPreferenceRow(
                icon = Icons.Default.Description,
                title = R.string.settings_license_content,
                subtitle = R.string.settings_license_content_desc,
                uriHandler = uriHandler,
                uri = "https://creativecommons.org/licenses/by-sa/4.0/",
            )
        }
        item {
            UriPreferenceRow(
                icon = Icons.Default.Code,
                title = R.string.settings_license_code,
                subtitle = R.string.settings_license_code_desc,
                uriHandler = uriHandler,
                uri = "https://github.com/agent7jacob-7177/word-of-the-world-android",
            )
        }
        item {
            ActionPreferenceRow(
                icon = Icons.Default.BugReport,
                label = stringResource(R.string.settings_report_problem),
                onClick = {
                    uriHandler.openUri(
                        "https://github.com/agent7jacob-7177/word-of-the-world-android/issues",
                    )
                },
            )
        }

        item { Column(modifier = Modifier.padding(16.dp)) { } }
    }
}

@Composable
private fun TimePickerDialogWrapper(
    time: LocalTime,
    onDismiss: () -> Unit,
    onTimeSelected: (LocalTime) -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_notification_time)) },
        text = {
            TimePickerDialog(
                initialTime = time,
                onTimeSelected = onTimeSelected,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_done))
            }
        },
    )
}

@Composable
private fun NotificationPreferenceRow(
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val notifIcon =
            if (enabled) {
                Icons.Default.Notifications
            } else {
                Icons.Default.NotificationsPaused
            }
        Icon(
            imageVector = notifIcon,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_daily_notification),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        val stateDesc =
            if (enabled) {
                stringResource(R.string.a11y_notification_enabled)
            } else {
                stringResource(R.string.a11y_notification_disabled)
            }
        Switch(
            checked = enabled,
            onCheckedChange = null,
            modifier = Modifier.semantics { stateDescription = stateDesc },
        )
    }
}

@Composable
private fun TimePreferenceRow(
    time: LocalTime,
    onOpenPicker: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPicker)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_notification_time),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = formatTime(time),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VersionPreferenceRow() {
    val context = LocalContext.current
    val appVersion =
        try {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                ?: "unknown"
        } catch (_: Exception) {
            "unknown"
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column {
            Text(
                text = stringResource(R.string.settings_version),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = appVersion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UriPreferenceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: Int,
    subtitle: Int,
    uriHandler: UriHandler,
    uri: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = { uriHandler.openUri(uri) })
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActionPreferenceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ThemeModeRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(mode) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                )
                Text(
                    text =
                        stringResource(
                            when (mode) {
                                ThemeMode.SYSTEM -> R.string.settings_theme_system
                                ThemeMode.LIGHT -> R.string.settings_theme_light
                                ThemeMode.DARK -> R.string.settings_theme_dark
                            },
                        ),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun TimePickerDialog(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
) {
    var hour by remember { mutableIntStateOf(initialTime.hour) }
    var minute by remember { mutableIntStateOf(initialTime.minute) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.settings_select_time),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Text(
                text = String.format(Locale.ROOT, "%02d", hour),
                style = MaterialTheme.typography.headlineMedium,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.TextButton(onClick = { hour = (hour + 1) % 24 }) {
                    Text("▲")
                }
                androidx.compose.material3.TextButton(onClick = { hour = (hour - 1 + 24) % 24 }) {
                    Text("▼")
                }
                androidx.compose.material3.Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                androidx.compose.material3.TextButton(onClick = { minute = (minute + 5) % 60 }) {
                    Text("▲")
                }
                androidx.compose.material3.TextButton(onClick = { minute = (minute - 5 + 60) % 60 }) {
                    Text("▼")
                }
            }
            androidx.compose.material3.Text(
                text = String.format(Locale.ROOT, "%02d", minute),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        TextButton(onClick = { onTimeSelected(LocalTime.of(hour, minute)) }) {
            Text(stringResource(R.string.settings_done))
        }
    }
}

private fun formatTime(time: LocalTime): String = String.format(Locale.ROOT, "%02d:%02d", time.hour, time.minute)

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
private fun requestNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
