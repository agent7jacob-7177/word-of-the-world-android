package com.code7.wordoftheworld.ui.passport

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.code7.wordoftheworld.ui.favorites.FavoritesScreen
import com.code7.wordoftheworld.ui.favoritesViewModel

/**
 * Passport tab: map of stamped countries, stamp grid, level bar, and a Favorites tab inside.
 * PLACEHOLDER: #125 replaces the body; for now it shows the existing favourites list.
 */
@Composable
fun PassportScreen(
    onOpenWord: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FavoritesScreen(onOpenWord = onOpenWord, viewModel = favoritesViewModel(), modifier = modifier)
}
