package com.code7.wordoftheworld.ui.quiz

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.domain.quiz.QuizMode
import java.time.LocalDate

fun quizViewModelFactory(
    wordId: String,
    mode: QuizMode,
    today: () -> LocalDate = { LocalDate.now() },
): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            val application = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
            val container = (application as WotwApp).container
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
