package com.code7.wordoftheworld.ui.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.a11y_open_word
import com.code7.wordoftheworld.resources.favorites_empty_state
import com.code7.wordoftheworld.resources.favorites_title
import com.code7.wordoftheworld.resources.remove_favorite
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesTitleBar() {
    TopAppBar(
        title = { Text(stringResource(Res.string.favorites_title)) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

@Composable
fun FavoritesScreen(
    onOpenWord: (String) -> Unit,
    viewModel: FavoritesViewModel,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    val favorites by viewModel.favorites.collectAsState()
    val feedback = LocalTouchFeedback.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { if (showTitle) FavoritesTitleBar() },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .contentWidth(ContentWidth.Reading),
        ) {
            if (favorites.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                    Text(
                        text = stringResource(Res.string.favorites_empty_state),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(favorites, key = { _, entry -> entry.word.id }) { index, entry ->
                        FavoriteListItem(
                            index = index,
                            entry = entry,
                            onToggleFavorite = { viewModel.toggleFavorite(entry.word.id) },
                            onOpen = {
                                feedback.play(FeedbackEvent.WORD_OPENED)
                                onOpenWord(entry.word.id)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteListItem(
    index: Int,
    entry: FavoritesEntry,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
) {
    OutlinedCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("favorites-item-$index")
                .clickable(
                    onClick = onOpen,
                    onClickLabel = stringResource(Res.string.a11y_open_word),
                ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.word.word,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = entry.word.meaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = entry.word.language.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.padding(start = 8.dp).testTag("favorites-remove-$index"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = stringResource(Res.string.remove_favorite),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
