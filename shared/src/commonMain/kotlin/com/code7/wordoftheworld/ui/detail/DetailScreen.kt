package com.code7.wordoftheworld.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.platform.LightStatusBarIcons
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.detail_back
import com.code7.wordoftheworld.resources.detail_not_found
import com.code7.wordoftheworld.share.rememberShareAction
import com.code7.wordoftheworld.ui.detailViewModel
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.WordPageActions
import com.code7.wordoftheworld.ui.word.WordPageHero
import com.code7.wordoftheworld.ui.word.WordPageLayout
import com.code7.wordoftheworld.ui.word.WordPageMaxWidth

/** The word page. [topInset] is the height of the status bar when the page is drawn under it. */
@Composable
fun DetailScreen(
    wordId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = detailViewModel(wordId),
    topInset: Dp = 0.dp,
    onPlayQuiz: (String, QuizMode) -> Unit = { _, _ -> },
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.markLearned()
    }

    LaunchedEffect(Unit) {
        viewModel.pronouncer.warmUp()
    }

    val surface = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
    when (val state = uiState) {
        is DetailUiState.Loading -> {
            MessageBox(onBack, surface, topInset) { CircularProgressIndicator() }
        }

        DetailUiState.NotFound -> {
            MessageBox(onBack, surface, topInset) { Text(stringResource(Res.string.detail_not_found)) }
        }

        is DetailUiState.Ready -> {
            ReadyContent(
                state = state,
                viewModel = viewModel,
                onBack = onBack,
                onPractice = { onPlayQuiz(state.word.id, QuizMode.REPLAY) },
                topInset = topInset,
                modifier = surface,
            )
        }
    }
}

@Composable
private fun MessageBox(
    onBack: () -> Unit,
    modifier: Modifier,
    topInset: Dp,
    content: @Composable () -> Unit,
) {
    Box(modifier.padding(top = topInset)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.detail_back))
        }
        Box(Modifier.align(Alignment.Center)) { content() }
    }
}

@Composable
private fun ReadyContent(
    state: DetailUiState.Ready,
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    onPractice: () -> Unit,
    topInset: Dp,
    modifier: Modifier,
) {
    val isFavorite by viewModel.isFavorite.collectAsState()
    val isLearned by viewModel.isLearned.collectAsState()
    val voice by viewModel.voice.collectAsState()
    val uriHandler = LocalUriHandler.current
    val share = rememberShareAction()
    val word = state.word
    val actions =
        WordPageActions(
            onBack = onBack,
            onToggleFavorite = viewModel::toggleFavorite,
            onPronounce = viewModel::pronounce,
            onShare = { share(word) },
            onPractice = onPractice,
            voice = voice,
        )
    val listState = rememberLazyListState()
    val heroOnTop by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    // White status bar icons while the gradient is behind them. On wide screens the page is capped, so the ends of
    // the status bar stay on the page colour.
    val windowPx = LocalWindowInfo.current.containerSize.width
    val windowWidth = with(LocalDensity.current) { windowPx.toDp() }
    if (topInset > 0.dp && heroOnTop && windowWidth <= WordPageMaxWidth) LightStatusBarIcons()
    WordContent(
        word = word,
        listState = listState,
        onOpenSource = uriHandler::openUri,
        hero = { WordPageHero(word, isFavorite, isLearned, actions, topInset = topInset) },
        modifier = modifier,
        layout = WordPageLayout(fullBleedHero = true, topInset = topInset),
    )
}
