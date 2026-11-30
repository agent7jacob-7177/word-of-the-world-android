package com.code7.wordoftheworld.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.today.TodayScreen
import com.code7.wordoftheworld.ui.today.TodayViewModel
import com.code7.wordoftheworld.ui.todayViewModel
import kotlinx.serialization.Serializable

@Serializable
object TodayRoute

@Serializable
object ExploreRoute

@Serializable
object FavoritesRoute

@Serializable
object SettingsRoute

@Serializable
data class WordRoute(
    val id: String,
)

private data class NavItem(
    val route: Any,
    val label: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val index: Int,
)

@Composable
private fun TodayDestination(
    viewModel: TodayViewModel? = null,
    uiState: TodayViewModel.TodayUiState? = null,
) {
    val state =
        uiState ?: run {
            val vm =
                viewModel ?: run {
                    val context = LocalContext.current
                    val app = context.applicationContext as WotwApp
                    app.todayViewModel()
                }
            val s by vm.uiState.collectAsState(TodayViewModel.TodayUiState.Loading)
            s
        }
    TodayScreen(
        uiState = state,
        onToggleFavorite = {
            if (viewModel != null) {
                viewModel.toggleFavorite()
            }
        },
    )
}

@Composable
private fun ExploreDestination() {
    Text(text = "Explore screen")
}

@Composable
private fun FavoritesDestination() {
    Text(text = "Favorites screen")
}

@Composable
private fun WordDestination(id: String) {
    Text(text = "Word detail: $id")
}

@Composable
fun WotwNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
    todayViewModel: TodayViewModel? = null,
    todayUiState: TodayViewModel.TodayUiState? = null,
) {
    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    val items = listOf(TodayRoute, ExploreRoute, FavoritesRoute, SettingsRoute)
    val labels =
        listOf(
            R.string.tab_today,
            R.string.tab_explore,
            R.string.tab_favorites,
            R.string.tab_settings,
        )
    val icons = listOf(Icons.Default.Today, Icons.Default.Explore, Icons.Default.Favorite, Icons.Default.Settings)

    val navBarItems =
        items.mapIndexed { index: Int, route: Any ->
            NavItem(route, labels[index], icons[index], index)
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                navBarItems.forEachIndexed { index: Int, item: NavItem ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, stringResource(item.label)) },
                        label = { Text(stringResource(item.label)) },
                        selected = selectedItem == index,
                        onClick = {
                            selectedItem = index
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier =
                            if (item.index == 3) {
                                Modifier.testTag("settings_nav")
                            } else {
                                Modifier
                            },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<TodayRoute> { TodayDestination(todayViewModel, todayUiState) }
            composable<ExploreRoute> { ExploreDestination() }
            composable<FavoritesRoute> { FavoritesDestination() }
            composable<SettingsRoute> { SettingsScreen(onNavigateUp = {}) }
            composable("word/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: ""
                WordDestination(id)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WotwNavHostPreview() {
    androidx.compose.material3.MaterialTheme {
        WotwNavHost()
    }
}
