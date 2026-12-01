@file:Suppress("TooManyFunctions", "TopLevelPropertyNaming")

package com.code7.wordoftheworld.ui.explore

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.code7.wordoftheworld.ui.map.WorldMap
import com.code7.wordoftheworld.ui.quiz.rememberReduceMotion
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.word.wordSharedBounds

private const val PIN_SIZE_DP = 8
private const val PIN_STAGGER_MS = 80
private const val PIN_SCALE_MAX = 1.8f
private const val PIN_CORNER_DP = 4
private const val PIN_GLOW_ALPHA = 0.25f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpen: (String) -> Unit,
    viewModel: ExploreViewModel = exploreViewModel(),
) {
    val words by viewModel.words.collectAsState(emptyList())
    val continents by viewModel.availableContinents.collectAsState(emptyList())
    val selectedContinent by viewModel.selectedContinent.collectAsState(null)
    val query by viewModel.query.collectAsState("")
    val learnedIds by viewModel.learnedIds.collectAsState(emptySet())
    val countryCount by viewModel.countryCount.collectAsState(0)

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
                        val nWords = words.size
                        val nCountries = if (countryCount > 0) countryCount else words.size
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
            words = words,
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
    words: List<WordEntry>,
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
        if (words.isEmpty()) {
            ExploreEmptyState(innerPadding)
        } else {
            ExploreContent(words, learnedIds, onOpen)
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
    words: List<WordEntry>,
    learnedIds: Set<String>,
    onOpen: (String) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(8.dp))
        WorldMapSection(words, learnedIds, onOpen)
        Spacer(Modifier.height(12.dp))
        WordGrid(words, learnedIds, onOpen)
    }
}

@Composable
private fun WorldMapSection(
    words: List<WordEntry>,
    learnedIds: Set<String>,
    onOpen: (String) -> Unit,
) {
    val pinColorMap =
        buildMap<String, Color> {
            for (entry in words) {
                val accent = ContinentPalette.of(entry.word.continent).accent
                this[entry.word.id] = accent
            }
        }

    val pins =
        words
            .mapNotNull { entry ->
                val region = entry.word.regions.firstOrNull()
                if (region != null) Pair(region.lat, region.lon) else null
            }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(22.dp)),
        color = mapCardColor(),
        shape = RoundedCornerShape(22.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WorldMap(
                highlight = emptySet(),
                pins = pins,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
            )
            words.forEachIndexed { index, entry ->
                val region = entry.word.regions.firstOrNull()
                if (region != null) {
                    val accent = pinColorMap[entry.word.id] ?: Color.White
                    MapPin(
                        color = accent,
                        learned = entry.word.id in learnedIds,
                        index = index,
                        onOpen = { onOpen(entry.word.id) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.explore_map_your_words),
                style = MaterialTheme.typography.labelSmall,
                color = mapCardLabelColor(),
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 10.dp),
            )
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun MapPin(
    color: Color,
    learned: Boolean,
    index: Int,
    onOpen: () -> Unit,
) {
    val pinDescription = stringResource(R.string.explore_map_pin)
    val reduceMotion = rememberReduceMotion()
    val progress =
        remember {
            Animatable(
                initialValue = if (reduceMotion) 1f else 0f,
            )
        }
    LaunchedEffect(index) {
        if (!reduceMotion) {
            kotlinx.coroutines.delay((index * PIN_STAGGER_MS).toLong())
            progress.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
    }

    val pinSize = PIN_SIZE_DP.dp
    Box(
        modifier =
            Modifier
                .size(pinSize)
                .semantics { contentDescription = pinDescription }
                .clickable(
                    onClick = onOpen,
                ),
    ) {
        // Glow layer
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(
                        color.copy(alpha = PIN_GLOW_ALPHA),
                        RoundedCornerShape(PIN_CORNER_DP.dp),
                    ).graphicsLayer {
                        val s = progress.value * PIN_SCALE_MAX
                        scaleX = s
                        scaleY = s
                        alpha = progress.value
                    },
        )
        // Core layer
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(color, RoundedCornerShape(PIN_CORNER_DP.dp))
                    .graphicsLayer {
                        val s = progress.value * PIN_SCALE_MAX
                        scaleX = s
                        scaleY = s
                        alpha = progress.value
                    },
        )
        if (learned) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .background(Color.White, RoundedCornerShape(PIN_CORNER_DP.dp)),
            )
        }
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

/** The map sits on a dark card in both themes; inverseSurface would turn it into a bright tile in dark mode. */
@Composable
private fun mapCardColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() <
        MapCard.DARK_LUMINANCE
    ) {
        scheme.surfaceContainerHigh
    } else {
        scheme.inverseSurface
    }
}

@Composable
private fun mapCardLabelColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() < MapCard.DARK_LUMINANCE) scheme.onSurface else scheme.inverseOnSurface
}

private object MapCard {
    const val DARK_LUMINANCE = 0.5f
}
