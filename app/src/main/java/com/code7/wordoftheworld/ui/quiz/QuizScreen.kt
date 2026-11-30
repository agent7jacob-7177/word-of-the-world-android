package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.code7.wordoftheworld.domain.quiz.QuizMode

/**
 * Entry point of the quiz flow (rounds, then results). PLACEHOLDER: #123 replaces the body.
 * [onClose] leaves the quiz; [onOpenPassport] is used by the results screen.
 */
@Composable
fun QuizScreen(
    wordId: String,
    mode: QuizMode,
    onClose: () -> Unit,
    onOpenPassport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$wordId ${mode.name}")
        TextButton(onClick = onClose) { Text("close") }
        TextButton(onClick = onOpenPassport) { Text("passport") }
    }
}
