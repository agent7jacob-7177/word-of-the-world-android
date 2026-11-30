package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** PLACEHOLDER: #124 replaces the body (score ring, confetti, streak flame, stamp thump, share). */
@Composable
fun QuizResultsScreen(
    state: QuizResultsState,
    onShareStamp: () -> Unit,
    onOpenPassport: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${state.correct}/${state.total}")
        TextButton(onClick = onShareStamp) { Text("share") }
        TextButton(onClick = onOpenPassport) { Text("passport") }
        TextButton(onClick = onDone) { Text("done") }
    }
}
