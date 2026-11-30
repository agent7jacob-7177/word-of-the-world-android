package com.code7.wordoftheworld.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalTime

class SettingsViewModel(
    application: android.app.Application,
) : AndroidViewModel(application) {
    private val repository: SettingsRepository =
        try {
            (application.applicationContext as com.code7.wordoftheworld.WotwApp)
                .container.settingsRepository
        } catch (_: ClassCastException) {
            SettingsRepository.create(application.applicationContext)
        }

    val themeMode: StateFlow<ThemeMode> =
        repository.themeMode.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ThemeMode.SYSTEM,
        )

    val notificationsEnabled: StateFlow<Boolean> =
        repository.notificationsEnabled.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            false,
        )

    val notificationTime: StateFlow<LocalTime> =
        repository.notificationTime.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            LocalTime.of(8, 0),
        )

    suspend fun setThemeMode(mode: ThemeMode) {
        repository.setThemeMode(mode)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        repository.setNotificationsEnabled(enabled)
    }

    suspend fun setNotificationTime(time: LocalTime) {
        repository.setNotificationTime(time)
    }
}
