package com.code7.wordoftheworld.ui.settings

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.AppContainer

fun settingsViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            SettingsViewModel(
                container.settingsRepository,
                container.progressRepository,
                container.packRepository,
            )
        }
    }
