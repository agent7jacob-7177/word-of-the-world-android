@file:Suppress("TooManyFunctions", "TopLevelPropertyNaming")

package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.ui.components.fitScale
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.word.wordSharedBounds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpen: (String) -> Unit,
    viewModel: ExploreViewModel = exploreViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState(ExploreUiState())
    val continents by viewModel.availableContinents.collectAsState(emptyList())
    val selectedContinent by viewModel.selectedContinent.collectAsState(null)
    val query by viewModel.query.collectAsState("")
    val learnedIds by viewModel.learnedIds.collectAsState(emptySet())

    val nWords = uiState.unlockedCount
    val nCountries = uiState.unlockedCountries

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.explore_title),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text =
                                pluralStringResource(R.plurals.explore_subtitle_words, nWords, nWords) + " " +
                                    pluralStringResource(R.plurals.explore_subtitle_countries, nCountries, nCountries),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
    ) { innerPadding ->
        ExploreScreenContent(
            uiState = uiState,
            learnedIds = learnedIds,
            onOpen = onOpen,
            innerPadding = innerPadding,
            query = query,
            onQueryChange = viewModel::setQuery,
            continents = continents,
            selectedContinent = selectedContinent,
            onContinentClick = { c ->
                if (c == selectedContinent) {
                    viewModel.setContinent(null)
                } else {
                    viewModel.setContinent(c)
                }
            },
        )
    }
}

@Composable
private fun ExploreScreenContent(
    uiState: ExploreUiState,
    learnedIds: Set<String>,
    onOpen: (String) -> Unit,
    innerPadding: PaddingValues,
    query: String,
    onQueryChange: (String) -> Unit,
    continents: List<String>,
    selectedContinent: String?,
    onContinentClick: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
    ) {
        ExploreTopBar(
            query = query,
            onQueryChange = onQueryChange,
            continents = continents,
            selectedContinent = selectedContinent,
            onContinentClick = onContinentClick,
        )
        if (uiState.unlockedWords.isEmpty() && uiState.lockedWords.isEmpty()) {
            ExploreEmptyState(innerPadding)
        } else {
            // While searching, results take the map's place: on small phones the map and keyboard left no room.
            ExploreContent(uiState, learnedIds, onOpen, showMap = query.isBlank())
        }
    }
}

@Composable
private fun ExploreEmptyState(innerPadding: PaddingValues) {
    Column(
        modifier =
            Modifier
                .padding(innerPadding)
                .fillMaxSize(),
    ) {
        Text(
            text = stringResource(R.string.explore_empty),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun ExploreContent(
    uiState: ExploreUiState,
    learnedIds: Set<String>,
    onOpen: (String) -> Unit,
    showMap: Boolean = true,
) {
    Column(modifier = Modifier.padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(8.dp))
        if (showMap) ExploreMapSection(uiState, onOpen)
        WordGrid(uiState.unlockedWords, learnedIds, onOpen)
    }
}

@Composable
private fun ExploreMapSection(
    uiState: ExploreUiState,
    onOpen: (String) -> Unit,
) {
    Column {
        ExploreMap(
            clusters = uiState.countryClusters,
            todayIso = uiState.todayIso,
            unlockedCount = uiState.unlockedCount,
            totalCount = uiState.totalCount,
            onClusterClick = { cluster ->
                // Until the peek and teaser sheets land (E4), an unlocked country opens its newest word.
                uiState.unlockedWords.firstOrNull { it.countryIso == cluster.iso }?.let { onOpen(it.id) }
            },
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ExploreTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    continents: List<String>,
    selectedContinent: String?,
    onContinentClick: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        // Search bar inline
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            placeholder = {
                Text(stringResource(R.string.explore_search_hint))
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    stringResource(R.string.a11y_search),
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Default.Clear,
                            stringResource(R.string.a11y_clear_search),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(25.dp),
            colors =
                androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    disabledContainerColor = MaterialTheme.colorScheme.surface,
                ),
        )
        if (continents.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(continents) { continent ->
                    ContinentChip(
                        label = continent,
                        selected = continent == selectedContinent,
                        onClick = onContinentClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinentChip(
    label: String,
    selected: Boolean,
    onClick: (String) -> Unit,
) {
    val continent = Continent.entries.firstOrNull { it.name == label.uppercase().replace(" ", "_") }
    val accent = continent?.let { ContinentPalette.of(it).accent } ?: MaterialTheme.colorScheme.primary
    val bg = if (selected) accent else Color.Transparent
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface

    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = { onClick(label) },
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .width(9.dp)
                            .height(9.dp)
                            .background(bg, RoundedCornerShape(4.5.dp)),
                )
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg)
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordGrid(
    words: List<WordEntry>,
    learnedIds: Set<String>,
    onOpen: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(words, key = { it.id }) { entry ->
            WordCard(
                entry = entry,
                isLearned = entry.id in learnedIds,
                onOpen = onOpen,
                modifier = Modifier.staggeredEntrance(words.indexOf(entry), key = entry.id),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Suppress("LongMethod")
@Composable
private fun WordCard(
    entry: WordEntry,
    isLearned: Boolean,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ContinentPalette.of(entry.word.continent)
    val countryIso =
        entry.word.regions
            .firstOrNull()
            ?.countryIso2 ?: ""
    val flag = flagEmoji(countryIso)
    val openLabel = stringResource(R.string.a11y_open_word)

    Column(
        modifier =
            modifier
                .wordSharedBounds(entry.id)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.brush)
                .clickable(
                    onClick = { onOpen(entry.id) },
                    onClickLabel = openLabel,
                ).padding(14.dp),
    ) {
        // Flag badge inline
        if (flag.isNotEmpty()) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.End)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = flag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
        // Word text inline
        Text(
            text = entry.wordText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp * fitScale(entry.wordText, CardWord.FIT_CHARS),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // Language text inline
        Text(
            text = entry.languageName,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.padding(top = 2.dp),
        )
        // Meaning text inline
        Text(
            text = entry.meaning,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.95f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        // Learned badge inline
        if (isLearned) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.End)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .padding(bottom = 10.dp, end = 12.dp),
            ) {
                Text(
                    text = "\u2713 ${stringResource(R.string.explore_learned_badge)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
fun exploreViewModel(): ExploreViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as WotwApp
    return androidx.lifecycle.viewmodel.compose.viewModel(
        factory = ExploreViewModelFactory(app.container),
    )
}

private object CardWord {
    const val FIT_CHARS = 11
}
