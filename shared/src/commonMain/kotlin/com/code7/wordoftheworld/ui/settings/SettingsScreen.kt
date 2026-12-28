@file:Suppress("TooManyFunctions")

package com.code7.wordoftheworld.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.code7.wordoftheworld.appContainer
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.notify.NotificationAccess
import com.code7.wordoftheworld.notify.NotificationToggle
import com.code7.wordoftheworld.notify.rememberNotificationAccess
import com.code7.wordoftheworld.platform.appVersionName
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.a11y_notification_disabled
import com.code7.wordoftheworld.resources.a11y_notification_enabled
import com.code7.wordoftheworld.resources.a11y_settings_back
import com.code7.wordoftheworld.resources.a11y_theme_swatch
import com.code7.wordoftheworld.resources.settings_about
import com.code7.wordoftheworld.resources.settings_daily_notification
import com.code7.wordoftheworld.resources.settings_daily_word
import com.code7.wordoftheworld.resources.settings_dedication
import com.code7.wordoftheworld.resources.settings_done
import com.code7.wordoftheworld.resources.settings_explorer_profile
import com.code7.wordoftheworld.resources.settings_level_fmt
import com.code7.wordoftheworld.resources.settings_license_code
import com.code7.wordoftheworld.resources.settings_license_code_desc
import com.code7.wordoftheworld.resources.settings_license_content
import com.code7.wordoftheworld.resources.settings_license_content_desc
import com.code7.wordoftheworld.resources.settings_notification_time
import com.code7.wordoftheworld.resources.settings_notifications_blocked
import com.code7.wordoftheworld.resources.settings_open_settings
import com.code7.wordoftheworld.resources.settings_preview_today_word
import com.code7.wordoftheworld.resources.settings_privacy
import com.code7.wordoftheworld.resources.settings_privacy_desc
import com.code7.wordoftheworld.resources.settings_report_problem
import com.code7.wordoftheworld.resources.settings_select_time
import com.code7.wordoftheworld.resources.settings_sound_touch
import com.code7.wordoftheworld.resources.settings_sounds
import com.code7.wordoftheworld.resources.settings_sounds_desc
import com.code7.wordoftheworld.resources.settings_stamps
import com.code7.wordoftheworld.resources.settings_streak_day
import com.code7.wordoftheworld.resources.settings_swatch_dark
import com.code7.wordoftheworld.resources.settings_swatch_light
import com.code7.wordoftheworld.resources.settings_swatch_system
import com.code7.wordoftheworld.resources.settings_theme
import com.code7.wordoftheworld.resources.settings_title
import com.code7.wordoftheworld.resources.settings_version
import com.code7.wordoftheworld.resources.settings_vibration
import com.code7.wordoftheworld.resources.settings_vibration_desc
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.GradientHero
import com.code7.wordoftheworld.ui.components.SectionCard
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalFeedbackSwitches
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.deviceHasHaptics
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource

private object Profile {
    const val LEVEL_BAR_ANIM_MS = 800
    const val PROFILE_SPACER_DP = 8
    const val ICON_SIZE_DP = 28
    const val SPACER_SMALL_DP = 8
    const val SPACER_MEDIUM_DP = 16
    const val PROGRESS_BAR_HEIGHT_DP = 6
    const val PROGRESS_BAR_RADIUS_DP = 3
    const val SOUND_STAGGER_INDEX = 3
    const val ABOUT_STAGGER_INDEX = 4
    const val REPORT_STAGGER_INDEX = 5
    const val BOTTOM_PAD_DP = 16
}

@Composable
@Suppress("LongMethod")
fun SettingsScreen(
    onNavigateUp: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel =
        viewModel(
            factory =
                settingsViewModelFactory(
                    appContainer(),
                ),
        ),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val notificationTime by viewModel.notificationTime.collectAsStateWithLifecycle()
    val soundsOn by viewModel.soundsOn.collectAsStateWithLifecycle()
    val vibrationOn by viewModel.vibrationOn.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val todayWord by viewModel.todayWord.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationAccess = rememberNotificationAccess()
    val coroutineScope = rememberCoroutineScope()
    val blockedMessage = stringResource(Res.string.settings_notifications_blocked)
    val openSettingsLabel = stringResource(Res.string.settings_open_settings)
    // Re-read on resume: the user may have changed the permission in system settings.
    var notificationsAllowed by remember { mutableStateOf(notificationAccess.isGranted()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsAllowed = notificationAccess.isGranted() }
    var showTimePicker by remember { mutableIntStateOf(0) }

    val uriHandler = LocalUriHandler.current
    // The app's own Scaffold already pads for the status bar and the bottom bar.
    Scaffold(
        modifier = modifier.fillMaxSize().contentWidth(ContentWidth.Reading),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                windowInsets = WindowInsets(0),
                navigationIcon = {
                    if (onNavigateUp != null) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.a11y_settings_back),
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
            progress = progress,
            todayWord = todayWord,
            notificationAccess = notificationAccess,
            notificationsAllowed = notificationsAllowed,
            onNotificationsDenied = {
                coroutineScope.launch {
                    val result =
                        snackbarHostState.showSnackbar(
                            message = blockedMessage,
                            actionLabel = openSettingsLabel,
                            duration = SnackbarDuration.Long,
                        )
                    if (result == SnackbarResult.ActionPerformed) notificationAccess.openSettings()
                }
            },
            coroutineScope = coroutineScope,
            viewModel = viewModel,
            innerPadding = innerPadding,
            uriHandler = uriHandler,
            notificationTime = notificationTime,
            soundsOn = soundsOn,
            vibrationOn = vibrationOn,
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
    progress: Progress,
    todayWord: com.code7.wordoftheworld.data.pack.Word?,
    notificationAccess: NotificationAccess,
    notificationsAllowed: Boolean,
    onNotificationsDenied: () -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    viewModel: SettingsViewModel,
    innerPadding: PaddingValues,
    uriHandler: UriHandler,
    notificationTime: LocalTime,
    soundsOn: Boolean,
    vibrationOn: Boolean,
    onShowTimePicker: () -> Unit,
) {
    val reduceMotion = rememberReduceMotion()
    LazyColumn(
        modifier = Modifier.padding(innerPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Explorer profile card
        item {
            ExplorerProfileCard(
                progress = progress,
                modifier = Modifier.staggeredEntrance(0),
            )
        }

        // Daily word section
        item {
            DailyWordSection(
                notificationsEnabled = notificationsEnabled,
                todayWord = todayWord,
                notificationTime = notificationTime,
                onOpenPicker = onShowTimePicker,
                showBlockedHint = NotificationToggle.isBlocked(notificationsEnabled, notificationsAllowed),
                onOpenNotificationSettings = notificationAccess::openSettings,
                onToggle = {
                    when (NotificationToggle.decide(notificationsEnabled, notificationsAllowed)) {
                        NotificationToggle.Decision.TurnOff -> {
                            coroutineScope.launch { viewModel.setNotificationsEnabled(false) }
                        }

                        NotificationToggle.Decision.TurnOn -> {
                            coroutineScope.launch { viewModel.setNotificationsEnabled(true) }
                        }

                        NotificationToggle.Decision.AskPermission -> {
                            coroutineScope.launch {
                                if (notificationAccess.request()) {
                                    viewModel.setNotificationsEnabled(true)
                                } else {
                                    onNotificationsDenied()
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.staggeredEntrance(1),
            )
        }

        // Theme section
        item {
            ThemeSection(
                selected = themeMode,
                onSelect = { mode ->
                    viewModel.setThemeMode(mode)
                },
                modifier = Modifier.staggeredEntrance(2),
            )
        }

        // Sound and touch section
        item {
            SoundAndTouchSection(
                soundsOn = soundsOn,
                vibrationOn = vibrationOn,
                onSoundsChange = viewModel::setSoundsOn,
                onVibrationChange = viewModel::setVibrationOn,
                modifier = Modifier.staggeredEntrance(Profile.SOUND_STAGGER_INDEX),
            )
        }

        // Divider before About
        item { HorizontalDivider() }

        // About section
        item {
            AboutSection(
                uriHandler = uriHandler,
                modifier = Modifier.staggeredEntrance(Profile.ABOUT_STAGGER_INDEX),
            )
        }

        // Report a problem
        item {
            ActionPreferenceRow(
                icon = Icons.Default.BugReport,
                label = stringResource(Res.string.settings_report_problem),
                onClick = {
                    uriHandler.openUri(SettingsLinks.ISSUES)
                },
                modifier = Modifier.staggeredEntrance(Profile.REPORT_STAGGER_INDEX),
            )
        }

        // Bottom spacer
        item { Column(modifier = Modifier.padding(Profile.BOTTOM_PAD_DP.dp)) { } }
    }
}

@Composable
@Suppress("LongMethod")
private fun ExplorerProfileCard(
    progress: Progress,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val levelProgress = progress.levelProgress
    val animatedProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(levelProgress) {
        if (!reduceMotion) {
            animatedProgress.animateTo(1f, tween(Profile.LEVEL_BAR_ANIM_MS))
        }
    }

    val colorScale = animatedProgress.value.coerceIn(0f, 1f)
    val currentProgress = levelProgress * colorScale

    GradientHero(
        colors = ContinentPalette.of(Continent.ASIA),
        modifier = modifier,
    ) {
        Column {
            ExplorerHeader(
                level = progress.level,
            )
            Spacer(modifier = Modifier.height(Profile.PROFILE_SPACER_DP.dp))
            ExplorerStreakRow(stamps = progress.stamps.size, streak = progress.streak)
            Spacer(modifier = Modifier.height(Profile.PROFILE_SPACER_DP.dp))
            ExplorerProgressBar(currentProgress)
        }
    }
}

@Composable
private fun ExplorerHeader(level: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.Public,
            contentDescription = null,
            modifier = Modifier.size(Profile.ICON_SIZE_DP.dp),
            tint = Color.White,
        )
        Spacer(modifier = Modifier.width(Profile.SPACER_SMALL_DP.dp))
        Text(
            text = stringResource(Res.string.settings_explorer_profile),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(Res.string.settings_level_fmt, level),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun ExplorerStreakRow(
    stamps: Int,
    streak: Int,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = pluralStringResource(Res.plurals.settings_stamps, stamps, stamps),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(modifier = Modifier.width(Profile.SPACER_MEDIUM_DP.dp))
        Text(
            text = stringResource(Res.string.settings_streak_day, streak),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun ExplorerProgressBar(progress: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(Profile.PROGRESS_BAR_HEIGHT_DP.dp)
                    .clip(RoundedCornerShape(Profile.PROGRESS_BAR_RADIUS_DP.dp))
                    .background(Color.White.copy(alpha = 0.2f)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(progress)
                        .height(Profile.PROGRESS_BAR_HEIGHT_DP.dp)
                        .clip(RoundedCornerShape(Profile.PROGRESS_BAR_RADIUS_DP.dp))
                        .background(Color.White),
            )
        }
    }
}

@Composable
private fun DailyWordSection(
    notificationsEnabled: Boolean,
    todayWord: com.code7.wordoftheworld.data.pack.Word?,
    notificationTime: LocalTime,
    onOpenPicker: () -> Unit,
    onToggle: () -> Unit,
    showBlockedHint: Boolean,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewVisible by remember { mutableIntStateOf(if (notificationsEnabled) 1 else 0) }

    LaunchedEffect(notificationsEnabled) {
        previewVisible = if (notificationsEnabled) 1 else 0
    }

    SectionCard(
        title = stringResource(Res.string.settings_daily_word),
        icon = Icons.Default.Notifications,
        modifier = modifier,
    ) {
        NotificationPreferenceRow(
            enabled = notificationsEnabled,
            onToggle = onToggle,
        )

        if (showBlockedHint) {
            Row(
                modifier = Modifier.fillMaxWidth().testTag("settings-notification-blocked"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.settings_notifications_blocked),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenNotificationSettings) {
                    Text(stringResource(Res.string.settings_open_settings))
                }
            }
        }

        AnimatedVisibility(
            visible = previewVisible == 1,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            todayWord?.let { word ->
                NotificationPreviewCard(word = word)
            }
        }

        TimePreferenceRow(
            time = notificationTime,
            onOpenPicker = onOpenPicker,
        )
    }
}

@Composable
private fun NotificationPreviewCard(word: com.code7.wordoftheworld.data.pack.Word) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val flag = word.regions.firstOrNull()?.countryIso2 ?: ""
                val flagText = if (flag.isNotEmpty()) " ${flagEmoji(flag)}" else ""
                Text(
                    text = stringResource(Res.string.settings_preview_today_word, word.word + flagText),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                text = word.meaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ThemeSection(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeLabels =
        mapOf(
            ThemeMode.SYSTEM to Res.string.settings_swatch_system,
            ThemeMode.LIGHT to Res.string.settings_swatch_light,
            ThemeMode.DARK to Res.string.settings_swatch_dark,
        )

    SectionCard(
        title = stringResource(Res.string.settings_theme),
        icon = Icons.Default.Palette,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                ThemeSwatchTile(
                    label = stringResource(themeLabels[mode]!!),
                    selected = selected == mode,
                    onSelect = { onSelect(mode) },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("settings-theme-${mode.name.lowercase()}")
                            .staggeredEntrance(index),
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchTile(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val stateDesc = stringResource(Res.string.a11y_theme_swatch, label)

    Column(
        modifier =
            modifier
                .selectable(
                    selected = selected,
                    onClick = onSelect,
                    role = Role.RadioButton,
                    interactionSource = interactionSource,
                    indication = null,
                ).clip(RoundedCornerShape(12.dp))
                .then(if (selected) Modifier.padding(1.5.dp) else Modifier)
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    RoundedCornerShape(12.dp),
                ).semantics {
                    this.stateDescription = stateDesc
                },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Swatch preview circle
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            val swatchColor =
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                }
            Canvas(modifier = Modifier.size(24.dp)) {
                val size = size.minDimension
                drawCircle(
                    color = swatchColor,
                    radius = size / 2,
                    style = Stroke(width = 2f),
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(vertical = 6.dp),
        )
    }
}

@Composable
private fun AboutSection(
    uriHandler: UriHandler,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(Res.string.settings_about),
        icon = Icons.Default.Info,
        modifier = modifier,
    ) {
        VersionPreferenceRow()
        UriPreferenceRow(
            icon = Icons.Default.Description,
            title = Res.string.settings_license_content,
            subtitle = Res.string.settings_license_content_desc,
            uriHandler = uriHandler,
            uri = SettingsLinks.CONTENT_LICENSE,
        )
        UriPreferenceRow(
            icon = Icons.Default.Code,
            title = Res.string.settings_license_code,
            subtitle = Res.string.settings_license_code_desc,
            uriHandler = uriHandler,
            uri = SettingsLinks.SOURCE_REPO,
        )
        UriPreferenceRow(
            icon = Icons.Default.PrivacyTip,
            title = Res.string.settings_privacy,
            subtitle = Res.string.settings_privacy_desc,
            uriHandler = uriHandler,
            uri = SettingsLinks.PRIVACY_POLICY,
        )
        Text(
            text = stringResource(Res.string.settings_dedication),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        title = { Text(stringResource(Res.string.settings_notification_time)) },
        text = {
            TimePickerDialog(
                initialTime = time,
                onTimeSelected = onTimeSelected,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.settings_done))
            }
        },
    )
}

/** "Sounds" and "Vibration"; switching one ON plays SELECT, switching OFF plays nothing. */
@Composable
private fun SoundAndTouchSection(
    soundsOn: Boolean,
    vibrationOn: Boolean,
    onSoundsChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalTouchFeedback.current
    val switches = LocalFeedbackSwitches.current
    SectionCard(
        title = stringResource(Res.string.settings_sound_touch),
        icon = Icons.AutoMirrored.Filled.VolumeUp,
        modifier = modifier,
    ) {
        SwitchPreferenceRow(
            icon = if (soundsOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            title = stringResource(Res.string.settings_sounds),
            subtitle = stringResource(Res.string.settings_sounds_desc),
            checked = soundsOn,
            onCheckedChange = { on ->
                switches.sounds = on
                onSoundsChange(on)
                if (on) feedback.play(FeedbackEvent.SELECT)
            },
            modifier = Modifier.testTag("settings-sounds-toggle"),
        )
        if (deviceHasHaptics()) {
            SwitchPreferenceRow(
                icon = Icons.Default.Vibration,
                title = stringResource(Res.string.settings_vibration),
                subtitle = stringResource(Res.string.settings_vibration_desc),
                checked = vibrationOn,
                onCheckedChange = { on ->
                    switches.vibration = on
                    onVibrationChange(on)
                    if (on) feedback.play(FeedbackEvent.SELECT)
                },
                modifier = Modifier.testTag("settings-vibration-toggle"),
            )
        }
    }
}

/** Looks like the notification row; the whole row is one 48 dp switch target. */
@Composable
private fun SwitchPreferenceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(Profile.BOTTOM_PAD_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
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
                .testTag("settings-notification-toggle")
                .clickable(onClick = onToggle)
                .padding(Profile.BOTTOM_PAD_DP.dp),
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
                text = stringResource(Res.string.settings_daily_notification),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        val stateDesc =
            if (enabled) {
                stringResource(Res.string.a11y_notification_enabled)
            } else {
                stringResource(Res.string.a11y_notification_disabled)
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
                .testTag("settings-notification-time")
                .clickable(onClick = onOpenPicker)
                .padding(Profile.BOTTOM_PAD_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.settings_notification_time),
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
    val appVersion = appVersionName()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(Profile.BOTTOM_PAD_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column {
            Text(
                text = stringResource(Res.string.settings_version),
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
    title: StringResource,
    subtitle: StringResource,
    uriHandler: UriHandler,
    uri: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = { uriHandler.openUri(uri) })
                .padding(Profile.BOTTOM_PAD_DP.dp),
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
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(Profile.BOTTOM_PAD_DP.dp),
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

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

private fun formatTime(time: LocalTime): String = "${twoDigits(time.hour)}:${twoDigits(time.minute)}"

@Composable
private fun TimePickerDialog(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
) {
    var hour by remember { mutableIntStateOf(initialTime.hour) }
    var minute by remember { mutableIntStateOf(initialTime.minute) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(Profile.BOTTOM_PAD_DP.dp)) {
        Text(
            text = stringResource(Res.string.settings_select_time),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Text(
                text = twoDigits(hour),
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
                text = twoDigits(minute),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        TextButton(onClick = { onTimeSelected(LocalTime(hour, minute)) }) {
            Text(stringResource(Res.string.settings_done))
        }
    }
}
