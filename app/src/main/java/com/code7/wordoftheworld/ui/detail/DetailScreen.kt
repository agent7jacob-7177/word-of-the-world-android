package com.code7.wordoftheworld.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.ui.detailViewModel
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.fullWordSections

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    wordId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = detailViewModel(wordId),
) {
    DetailContent(
        viewModel = viewModel,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailContent(
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val pronouncerReady by viewModel.pronouncerReady.collectAsState(false)

    LaunchedEffect(viewModel) {
        viewModel.markLearned()
    }

    LaunchedEffect(Unit) {
        viewModel.pronouncer.warmUp()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
    ) { innerPadding ->
        when (val state = uiState) {
            is DetailUiState.Loading -> {
                LoadingBox()
            }

            DetailUiState.NotFound -> {
                NotFoundBox()
            }

            is DetailUiState.Ready -> {
                ReadyContent(
                    state,
                    isFavorite,
                    viewModel,
                    pronouncerReady,
                    modifier,
                    innerPadding,
                )
            }
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun NotFoundBox() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.detail_not_found))
    }
}

@Composable
private fun ReadyContent(
    state: DetailUiState.Ready,
    isFavorite: Boolean,
    viewModel: DetailViewModel,
    pronouncerReady: Boolean,
    modifier: Modifier,
    innerPadding: androidx.compose.foundation.layout.PaddingValues,
) {
    val uriHandler = LocalUriHandler.current
    val share =
        com.code7.wordoftheworld.share
            .rememberShareAction()
    val iso = state.word.language.iso6393
    val onPronounce =
        if (pronouncerReady) {
            { viewModel.pronouncer.speak(state.word.word, iso) }
        } else {
            null
        }
    WordContent(
        word = state.word,
        isFavorite = isFavorite,
        onToggleFavorite = { viewModel.toggleFavorite() },
        onPronounce = onPronounce,
        onShare = { share(state.word) },
        modifier = modifier.padding(innerPadding),
        sections = { word -> fullWordSections(word, uriHandler::openUri) },
    )
}
