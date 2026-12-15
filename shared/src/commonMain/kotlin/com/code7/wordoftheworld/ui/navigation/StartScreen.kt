package com.code7.wordoftheworld.ui.navigation

import androidx.navigation.NavHostController
import com.code7.wordoftheworld.domain.quiz.QuizMode

/**
 * A screen to open right after launch, named by a short spec: `today`, `explore`, `explore:<id>`, `atlas`,
 * `passport`, `settings`, `word:<id>` or `quiz:<id>:<QuizMode>`. The iOS app reads it from the `-wotwScreen` launch
 * argument so the simulator screenshots in CI can reach every main screen without taps.
 */
sealed interface StartScreen {
    data class Tab(
        val route: Any,
    ) : StartScreen

    data object Atlas : StartScreen

    data class ExploreWord(
        val id: String,
    ) : StartScreen

    data class Word(
        val id: String,
    ) : StartScreen

    data class Quiz(
        val wordId: String,
        val mode: QuizMode,
    ) : StartScreen

    companion object {
        /** The screen for [spec], or null when it names none (including `welcome`, which is not a route). */
        fun parse(spec: String?): StartScreen? {
            val parts = spec?.trim()?.split(':').orEmpty()
            return when (parts.firstOrNull()?.lowercase()) {
                "today" -> Tab(TodayRoute)
                "explore" -> explore(parts)
                "passport" -> Tab(PassportRoute)
                "settings" -> Tab(SettingsRoute)
                "atlas" -> Atlas
                "word" -> parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.let(::Word)
                "quiz" -> quiz(parts)
                else -> null
            }
        }

        private fun explore(parts: List<String>): StartScreen? =
            if (parts.size == 1) {
                Tab(ExploreRoute)
            } else {
                parts[1].takeIf { it.isNotBlank() }?.let(::ExploreWord)
            }

        private fun quiz(parts: List<String>): Quiz? {
            val id = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
            val mode = parts.getOrNull(2)?.let { name -> QuizMode.entries.firstOrNull { it.name == name } }
            return Quiz(id, mode ?: QuizMode.entries.first())
        }
    }
}

/** Opens [screen] the way the app itself gets there (tabs keep their saved state, pushed screens stack). */
internal fun NavHostController.open(screen: StartScreen) {
    when (screen) {
        is StartScreen.Tab -> {
            if (screen.route != TodayRoute) {
                navigate(screen.route) {
                    popUpTo(graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                }
            }
        }

        StartScreen.Atlas -> {
            navigate(ExploreRoute) { launchSingleTop = true }
            navigate(AtlasRoute) { launchSingleTop = true }
        }

        is StartScreen.ExploreWord -> {
            navigate(ExploreRoute) {
                popUpTo(graph.startDestinationId) { saveState = true }
                launchSingleTop = true
            }
            getBackStackEntry<ExploreRoute>().savedStateHandle[NavKeys.SELECTED_WORD] = screen.id
        }

        is StartScreen.Word -> {
            navigate(DetailRoute(screen.id))
        }

        is StartScreen.Quiz -> {
            navigate(QuizRoute(screen.wordId, screen.mode.name))
        }
    }
}
