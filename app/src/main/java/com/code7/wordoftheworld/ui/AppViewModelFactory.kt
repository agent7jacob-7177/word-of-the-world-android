package com.code7.wordoftheworld.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.ui.today.TodayViewModel

fun WotwApp.todayViewModel(): TodayViewModel {
    val container = container
    val factory =
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(clazz: Class<T>): T {
                val viewModel =
                    TodayViewModel(
                        container.packRepository,
                        container.userRepository,
                    )
                @Suppress("UNCHECKED_CAST")
                return viewModel as T
            }
        }
    return ViewModelProvider(this as ViewModelStoreOwner, factory)[TodayViewModel::class.java]
}
