package com.code7.wordoftheworld.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.share.rememberShareAction
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.fullWordSections

@Composable
fun TodayScreen(
    uiState: TodayViewModel.TodayUiState,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    pronouncer: Pronouncer? = null,
) {
    val share = rememberShareAction()
    val uriHandler = LocalUriHandler.current
    val pronouncerReady = pronouncer?.ready?.collectAsState()?.value == true
    LaunchedEffect(pronouncer) {
        pronouncer?.warmUp()
    }
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp),
        )
        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        when (uiState) {
            is TodayViewModel.TodayUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            is TodayViewModel.TodayUiState.Error -> {
                Text(
                    text = uiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }

            is TodayViewModel.TodayUiState.Ready -> {
                WordContent(
                    word = uiState.word,
                    isFavorite = uiState.isFavorite,
                    onToggleFavorite = { onToggleFavorite?.invoke() },
                    onPronounce =
                        if (pronouncer != null && pronouncerReady) {
                            { pronouncer.speak(uiState.word.word, uiState.word.language.iso6393) }
                        } else {
                            null
                        },
                    onShare = { share(uiState.word) },
                    sections = { word -> fullWordSections(word, uriHandler::openUri) },
                )
            }
        }
    }
}
