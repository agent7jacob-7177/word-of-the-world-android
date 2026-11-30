package com.code7.wordoftheworld.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Public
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
import androidx.navigation.toRoute
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.ui.appViewModelFactory
import com.code7.wordoftheworld.ui.detail.DetailScreen
import com.code7.wordoftheworld.ui.explore.ExploreScreen
import com.code7.wordoftheworld.ui.exploreViewModel
import com.code7.wordoftheworld.ui.passport.PassportScreen
import com.code7.wordoftheworld.ui.quiz.QuizScreen
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.today.TodayScreen
import com.code7.wordoftheworld.ui.today.TodayViewModel
import kotlinx.serialization.Serializable

@Serializable
object TodayRoute

@Serializable
object ExploreRoute

@Serializable
object PassportRoute

/** Full-screen quiz flow; [mode] is a [QuizMode] name. */
@Serializable
data class QuizRoute(
    val wordId: String,
    val mode: String,
)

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
    val pronouncer = (LocalContext.current.applicationContext as WotwApp).container.pronouncer
    if (uiState != null) {
        TodayScreen(uiState = uiState, onToggleFavorite = { viewModel?.toggleFavorite() })
        return
    }
    val vm =
        viewModel ?: androidx.lifecycle.viewmodel.compose
            .viewModel<TodayViewModel>(factory = appViewModelFactory())
    val state by vm.uiState.collectAsState(TodayViewModel.TodayUiState.Loading)
    TodayScreen(
        uiState = state,
        onToggleFavorite = vm::toggleFavorite,
        pronouncer = pronouncer,
    )
}

@Serializable
data class DetailRoute(
    val wordId: String,
)

@Composable
fun WotwNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
    todayViewModel: TodayViewModel? = null,
    todayUiState: TodayViewModel.TodayUiState? = null,
) {
    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    val items = listOf(TodayRoute, ExploreRoute, PassportRoute, SettingsRoute)
    val labels =
        listOf(
            R.string.tab_today,
            R.string.tab_explore,
            R.string.tab_passport,
            R.string.tab_settings,
        )
    val icons = listOf(Icons.Default.Today, Icons.Default.Explore, Icons.Default.Public, Icons.Default.Settings)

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
        WotwNavGraph(navController, todayViewModel, todayUiState, Modifier.padding(innerPadding))
    }
}

@Preview(showBackground = true)
@Composable
fun WotwNavHostPreview() {
    androidx.compose.material3.MaterialTheme {
        WotwNavHost()
    }
}

@Composable
private fun WotwNavGraph(
    navController: NavHostController,
    todayViewModel: TodayViewModel?,
    todayUiState: TodayViewModel.TodayUiState?,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TodayRoute,
        modifier = modifier,
    ) {
        composable<TodayRoute> { TodayDestination(todayViewModel, todayUiState) }
        composable<ExploreRoute> {
            ExploreScreen(
                onOpen = { navController.navigate(DetailRoute(it)) },
                viewModel = exploreViewModel(),
            )
        }
        composable<PassportRoute> {
            PassportScreen(onOpenWord = { navController.navigate(DetailRoute(it)) })
        }
        composable<QuizRoute> { entry ->
            val route = entry.toRoute<QuizRoute>()
            QuizScreen(
                wordId = route.wordId,
                mode = QuizMode.valueOf(route.mode),
                onClose = { navController.popBackStack() },
                onOpenPassport = {
                    navController.navigate(PassportRoute) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<SettingsRoute> { SettingsScreen() }
        composable<DetailRoute> { entry ->
            DetailScreen(
                wordId = entry.toRoute<DetailRoute>().wordId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
