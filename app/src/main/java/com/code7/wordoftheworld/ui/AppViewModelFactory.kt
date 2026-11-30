package com.code7.wordoftheworld.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.ui.today.TodayViewModel

/** One factory for all screen ViewModels; screens call `viewModel(factory = appViewModelFactory())`. */
fun appViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { TodayViewModel(container.packRepository, container.userRepository) }
    }

@Composable
fun appViewModelFactory(): ViewModelProvider.Factory =
    appViewModelFactory((LocalContext.current.applicationContext as WotwApp).container)
