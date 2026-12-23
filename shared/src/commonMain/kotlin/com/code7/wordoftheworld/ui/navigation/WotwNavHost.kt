package com.code7.wordoftheworld.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.toRoute
import com.code7.wordoftheworld.appContainer
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.tab_explore
import com.code7.wordoftheworld.resources.tab_passport
import com.code7.wordoftheworld.resources.tab_settings
import com.code7.wordoftheworld.resources.tab_today
import com.code7.wordoftheworld.ui.appViewModelFactory
import com.code7.wordoftheworld.ui.detail.DetailScreen
import com.code7.wordoftheworld.ui.explore.AtlasScreen
import com.code7.wordoftheworld.ui.explore.ExploreDetailPane
import com.code7.wordoftheworld.ui.explore.ExplorePane
import com.code7.wordoftheworld.ui.explore.ExploreScreen
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import com.code7.wordoftheworld.ui.explore.explorePaneFor
import com.code7.wordoftheworld.ui.exploreViewModel
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.passport.PassportScreen
import com.code7.wordoftheworld.ui.quiz.QuizScreen
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.today.TodayScreen
import com.code7.wordoftheworld.ui.today.TodayViewModel
import com.code7.wordoftheworld.ui.word.LocalSharedTransitionScope
import com.code7.wordoftheworld.ui.word.ProvideWordTransitionScope
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.Serializable
import kotlin.time.Clock

@Serializable
object TodayRoute

@Serializable
object ExploreRoute

internal object NavKeys {
    const val SELECTED_WORD = "selectedWord"
}

/** "Your atlas", pushed from Explore's progress line. */
@Serializable
object AtlasRoute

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

@Composable
private fun TodayDestination(
    viewModel: TodayViewModel? = null,
    uiState: TodayViewModel.TodayUiState? = null,
    onPlayQuiz: (String, QuizMode) -> Unit,
) {
    val container = appContainer()
    if (uiState != null) {
        TodayScreen(
            uiState = uiState,
            onToggleFavorite = { viewModel?.toggleFavorite() },
            onPlayQuiz = onPlayQuiz,
        )
        return
    }
    val vm =
        viewModel ?: viewModel<TodayViewModel>(factory = appViewModelFactory())
    val state by vm.uiState.collectAsState(TodayViewModel.TodayUiState.Loading)
    // Streak, XP and "done" are judged against the day of the word on screen.
    val date =
        (state as? TodayViewModel.TodayUiState.Ready)?.date ?: Clock.System.todayIn(TimeZone.currentSystemDefault())
    val progress by remember(date) { container.progressRepository.progress(date) }.collectAsState(Progress())
    val dailyDone by remember(date) { container.progressRepository.dailyDone(date) }.collectAsState(false)
    TodayScreen(
        uiState = state,
        onToggleFavorite = vm::toggleFavorite,
        pronouncer = container.pronouncer,
        clipPlayer = container.clipPlayer,
        progress = progress,
        dailyDone = dailyDone,
        onPlayQuiz = onPlayQuiz,
    )
}

@Serializable
data class DetailRoute(
    val wordId: String,
)

private fun defaultNavItems(): List<NavItem> {
    val routes = listOf(TodayRoute, ExploreRoute, PassportRoute, SettingsRoute)
    val labels = listOf(Res.string.tab_today, Res.string.tab_explore, Res.string.tab_passport, Res.string.tab_settings)
    val icons = listOf(Icons.Default.Today, Icons.Default.Explore, Icons.Default.Public, Icons.Default.Settings)
    return routes.mapIndexed { index, route -> NavItem(route, labels[index], icons[index], index) }
}

@Composable
fun WotwNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
    todayViewModel: TodayViewModel? = null,
    todayUiState: TodayViewModel.TodayUiState? = null,
    startScreen: StartScreen? = null,
) {
    // Once per launch; the tab bar follows the destination like for any other navigation.
    if (startScreen != null) LaunchedEffect(startScreen) { navController.open(startScreen) }
    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    val navBarItems = remember { defaultNavItems() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val inQuiz = backStackEntry?.destination?.hasRoute<QuizRoute>() == true
    // Follow navigation that did not come from a tab tap (quiz -> passport, system back).
    val routeIndex = navBarItems.indexOfFirst { backStackEntry?.destination?.hasRoute(it.route::class) == true }
    LaunchedEffect(routeIndex) { if (routeIndex >= 0) selectedItem = routeIndex }

    val feedback = LocalTouchFeedback.current
    val onSelectNavItem: (Int, NavItem) -> Unit = { index, item ->
        if (index != selectedItem) feedback.play(FeedbackEvent.SELECT)
        selectedItem = index
        // On the atlas, the Explore tab goes back to Explore; restoring would reopen the atlas.
        if (item.route == ExploreRoute && backStackEntry?.destination?.hasRoute<AtlasRoute>() == true) {
            navController.popBackStack()
        } else {
            navController.navigate(item.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    AdaptiveNavShell(
        navBarItems = navBarItems,
        selectedItem = selectedItem,
        inQuiz = inQuiz,
        onSelectNavItem = onSelectNavItem,
        modifier = modifier,
    ) { topInset, contentModifier ->
        WotwNavGraph(
            navController = navController,
            todayViewModel = todayViewModel,
            todayUiState = todayUiState,
            topInset = topInset,
            modifier = contentModifier,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AdaptiveNavShell(
    navBarItems: List<NavItem>,
    selectedItem: Int,
    inQuiz: Boolean,
    onSelectNavItem: (Int, NavItem) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (topInset: Dp, contentModifier: Modifier) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val navLayout = navLayoutFor(widthDp = maxWidth.value, heightDp = maxHeight.value)
        val showSideNav = !inQuiz && navLayout != NavLayout.BottomBar
        val scaffoldInsets =
            if (showSideNav) {
                ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
            } else {
                ScaffoldDefaults.contentWindowInsets
            }

        Row(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = showSideNav,
                enter = slideInHorizontally { -it },
                exit = slideOutHorizontally { -it },
            ) {
                when (navLayout) {
                    NavLayout.Rail -> AppNavigationRail(navBarItems, selectedItem, onSelectNavItem)
                    NavLayout.Sidebar -> NavigationSidebar(navBarItems, selectedItem, onSelectNavItem)
                    NavLayout.BottomBar -> Unit
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentWindowInsets = scaffoldInsets,
                bottomBar = {
                    AnimatedVisibility(
                        visible = !inQuiz && navLayout == NavLayout.BottomBar,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                        BottomBar(navBarItems, selectedItem, onSelectNavItem)
                    }
                },
            ) { innerPadding ->
                // The word page transition needs one shared layout around all destinations.
                SharedTransitionLayout {
                    CompositionLocalProvider(
                        LocalSharedTransitionScope provides this,
                        LocalNavLayout provides navLayout,
                    ) {
                        content(innerPadding.calculateTopPadding(), Modifier.padding(innerPadding))
                    }
                }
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

@Composable
private fun WotwNavGraph(
    navController: NavHostController,
    todayViewModel: TodayViewModel?,
    todayUiState: TodayViewModel.TodayUiState?,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TodayRoute,
        modifier = modifier,
    ) {
        composable<TodayRoute> {
            TodayDestination(todayViewModel, todayUiState) { id, mode ->
                navController.navigate(QuizRoute(id, mode.name))
            }
        }
        composable<ExploreRoute> { entry ->
            ProvideWordTransitionScope(this) {
                ExploreDestination(entry = entry, navController = navController)
            }
        }
        composable<AtlasRoute> { entry ->
            // Explore's own ViewModel: it sits below on the back stack and keeps its search and filter.
            val explore = remember(entry) { navController.getBackStackEntry<ExploreRoute>() }
            val viewModel = viewModel<ExploreViewModel>(viewModelStoreOwner = explore, factory = appViewModelFactory())
            val state by viewModel.uiState.collectAsState()
            AtlasScreen(uiState = state, onBack = { navController.popBackStack() })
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
                onOpenPassport = { navController.leaveQuizForPassport() },
                topInset = topInset,
            )
        }
        composable<SettingsRoute> { SettingsScreen() }
        composable<DetailRoute> { entry ->
            ProvideWordTransitionScope(this) {
                DetailScreen(
                    wordId = entry.toRoute<DetailRoute>().wordId,
                    onBack = { navController.popBackStack() },
                    // Its hero is full-bleed, so this page alone also covers the status bar.
                    modifier = Modifier.extendUnderStatusBar(topInset),
                    topInset = topInset,
                    onPlayQuiz = { id, mode -> navController.navigate(QuizRoute(id, mode.name)) },
                )
            }
        }
    }
}

@Composable
private fun ExploreDestination(
    entry: androidx.navigation.NavBackStackEntry,
    navController: NavHostController,
) {
    val selectedWord by entry.savedStateHandle.getStateFlow<String?>(NavKeys.SELECTED_WORD, null).collectAsState()
    val pane = explorePaneFor(LocalNavLayout.current)
    val setSelection: (String?) -> Unit = { id -> entry.savedStateHandle[NavKeys.SELECTED_WORD] = id }
    if (pane == ExplorePane.Navigate && selectedWord != null) {
        LaunchedEffect(selectedWord) {
            val id = selectedWord ?: return@LaunchedEffect
            setSelection(null)
            navController.navigate(DetailRoute(id))
        }
    }
    val onOpen: (String) -> Unit = { id ->
        if (pane == ExplorePane.Navigate) navController.navigate(DetailRoute(id)) else setSelection(id)
    }
    ExploreDetailPane(
        pane = pane,
        selectedWordId = selectedWord,
        onClearSelection = { setSelection(null) },
        onPlayQuiz = { id, mode -> navController.navigate(QuizRoute(id, mode.name)) },
    ) {
        ExploreScreen(
            onOpen = onOpen,
            viewModel = exploreViewModel(),
            onOpenAtlas = { navController.navigate(AtlasRoute) { launchSingleTop = true } },
            selectedWordId = selectedWord.takeIf { pane != ExplorePane.Navigate },
        )
    }
}

/**
 * Results -> "See passport". The finished quiz is popped first; otherwise the Today tab's saved state
 * would bring the old results screen back the next time that tab is opened.
 */
internal fun NavHostController.leaveQuizForPassport() {
    popBackStack()
    navigate(PassportRoute) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
    }
}

/** Draws the content [inset] higher and taller than its slot, to reach under the status bar. */
internal fun Modifier.extendUnderStatusBar(inset: Dp): Modifier =
    layout { measurable, constraints ->
        val insetPx = inset.roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = insetPx))
        layout(placeable.width, (placeable.height - insetPx).coerceAtLeast(0)) {
            placeable.place(0, -insetPx)
        }
    }
