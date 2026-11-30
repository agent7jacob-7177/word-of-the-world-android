package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.ui.exploreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpen: (String) -> Unit,
    viewModel: ExploreViewModel = exploreViewModel(),
) {
    val words by viewModel.words.collectAsState()
    val continents by viewModel.availableContinents.collectAsState()
    val categories by viewModel.availableCategories.collectAsState()
    val query by viewModel.query.collectAsState()
    val selectedContinent by viewModel.selectedContinent.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_explore)) },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
    ) { innerPadding ->
        ExploreScreenContent(
            words = words,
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
            categories = categories,
            selectedCategory = selectedCategory,
            onCategoryClick = { c ->
                if (c == selectedCategory) {
                    viewModel.setCategory(null)
                } else {
                    viewModel.setCategory(c)
                }
            },
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ExploreScreenContent(
    words: List<WordEntry>,
    onOpen: (String) -> Unit,
    innerPadding: PaddingValues,
    query: String,
    onQueryChange: (String) -> Unit,
    continents: List<String>,
    selectedContinent: String?,
    onContinentClick: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String?,
    onCategoryClick: (String) -> Unit,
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
            categories = categories,
            selectedCategory = selectedCategory,
            onCategoryClick = onCategoryClick,
        )
        if (words.isEmpty()) {
            ExploreEmptyState(innerPadding)
        } else {
            ExploreWordList(words, onOpen, innerPadding)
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
private fun ExploreWordList(
    words: List<WordEntry>,
    onOpen: (String) -> Unit,
    innerPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.padding(innerPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        items(words, key = { it.id }) { entry ->
            WordListItem(entry, onOpen)
        }
    }
}

@Composable
private fun WordListItem(
    entry: WordEntry,
    onOpen: (String) -> Unit,
) {
    OutlinedCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClick = { onOpen(entry.id) },
                    onClickLabel = stringResource(R.string.a11y_open_word),
                ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = entry.wordText,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = entry.meaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = "${entry.languageName} · ${entry.countryName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ExploreTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    continents: List<String>,
    selectedContinent: String?,
    onContinentClick: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String?,
    onCategoryClick: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        ExploreSearchBar(query, onQueryChange)
        if (continents.isNotEmpty()) {
            FilterChipRow(
                label = stringResource(R.string.explore_continent),
                chips = continents,
                selected = selectedContinent,
                onClick = onContinentClick,
            )
        }
        if (categories.isNotEmpty()) {
            FilterChipRow(
                label = stringResource(R.string.explore_category),
                chips = categories,
                selected = selectedCategory,
                onClick = onCategoryClick,
            )
        }
    }
}

@Composable
private fun ExploreSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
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
    )
}

@Composable
private fun FilterChipRow(
    label: String,
    chips: List<String>,
    selected: String?,
    onClick: (String) -> Unit,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp).semantics { heading() },
        )
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            chips.forEach { chip ->
                val isSelected = chip == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onClick(chip) },
                    label = { Text(chip) },
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
