package com.code7.wordoftheworld.ui.quiz

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.domain.quiz.QuizMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

fun quizViewModelFactory(
    container: AppContainer,
    wordId: String,
    mode: QuizMode,
    today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            QuizViewModel(
                wordId = wordId,
                mode = mode,
                packRepository = container.packRepository,
                generator = container.quizGenerator,
                progress = container.progressRepository,
                today = today,
            )
        }
    }
