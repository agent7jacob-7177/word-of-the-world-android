package com.code7.wordoftheworld.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> =
        repository.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val notificationsEnabled: StateFlow<Boolean> =
        repository.notificationsEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val notificationTime: StateFlow<LocalTime> =
        repository.notificationTime.stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_TIME)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setNotificationTime(time: LocalTime) {
        viewModelScope.launch { repository.setNotificationTime(time) }
    }

    private companion object {
        val DEFAULT_TIME: LocalTime = LocalTime.of(8, 0)
    }
}
