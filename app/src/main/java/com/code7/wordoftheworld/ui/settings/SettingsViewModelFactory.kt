package com.code7.wordoftheworld.ui.settings

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.data.settings.SettingsRepository

fun settingsViewModelFactory(repository: SettingsRepository): ViewModelProvider.Factory =
    viewModelFactory { initializer { SettingsViewModel(repository) } }
