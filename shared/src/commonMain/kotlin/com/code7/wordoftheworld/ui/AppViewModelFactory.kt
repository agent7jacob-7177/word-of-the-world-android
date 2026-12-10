package com.code7.wordoftheworld.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.appContainer
import com.code7.wordoftheworld.ui.detail.DetailViewModel
import com.code7.wordoftheworld.ui.detail.DetailViewModelFactory
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import com.code7.wordoftheworld.ui.favorites.FavoritesViewModel
import com.code7.wordoftheworld.ui.favorites.FavoritesViewModelFactory
import com.code7.wordoftheworld.ui.today.TodayViewModel

/** One factory for all screen ViewModels; screens call `viewModel(factory = appViewModelFactory())`. */
fun appViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { TodayViewModel(container.packRepository, container.userRepository) }
        initializer { ExploreViewModel(container.packRepository, container.userRepository) }
    }

@Composable
fun appViewModelFactory(): ViewModelProvider.Factory = appViewModelFactory(appContainer())

@Composable
fun detailViewModel(wordId: String): DetailViewModel =
    androidx.lifecycle.viewmodel.compose.viewModel(
        key = "detail-$wordId",
        factory = DetailViewModelFactory(wordId, appContainer()),
    )

@Composable
fun favoritesViewModel(): FavoritesViewModel =
    androidx.lifecycle.viewmodel.compose.viewModel(
        factory = FavoritesViewModelFactory(appContainer()),
    )

@Composable
fun exploreViewModel(): ExploreViewModel =
    androidx.lifecycle.viewmodel.compose.viewModel(
        factory =
            com.code7.wordoftheworld.ui.explore.ExploreViewModelFactory(
                appContainer(),
            ),
    )
