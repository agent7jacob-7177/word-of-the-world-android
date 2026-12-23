package com.code7.wordoftheworld.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val progressRepository: ProgressRepository,
    private val packRepository: PackRepository,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> =
        repository.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val notificationsEnabled: StateFlow<Boolean> =
        repository.notificationsEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val soundsOn: StateFlow<Boolean> =
        repository.soundsOn.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val vibrationOn: StateFlow<Boolean> =
        repository.vibrationOn.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notificationTime: StateFlow<LocalTime> =
        repository.notificationTime.stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_TIME)

    val progress: StateFlow<Progress> =
        progressRepository
            .progress(
                Clock.System.todayIn(TimeZone.currentSystemDefault()),
            ).stateIn(viewModelScope, SharingStarted.Eagerly, Progress())

    val todayWord: StateFlow<Word?> =
        packRepository.pack
            .map { pack ->
                pack?.let { DailyWordSelector.wordFor(it, Clock.System.todayIn(TimeZone.currentSystemDefault())) }
            }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setSoundsOn(on: Boolean) {
        viewModelScope.launch { repository.setSoundsOn(on) }
    }

    fun setVibrationOn(on: Boolean) {
        viewModelScope.launch { repository.setVibrationOn(on) }
    }

    fun setNotificationTime(time: LocalTime) {
        viewModelScope.launch { repository.setNotificationTime(time) }
    }

    private companion object {
        val DEFAULT_TIME: LocalTime = LocalTime(8, 0)
    }
}
