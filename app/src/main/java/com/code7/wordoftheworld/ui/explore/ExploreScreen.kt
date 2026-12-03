@file:Suppress("TooManyFunctions", "TopLevelPropertyNaming")

package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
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
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.word.wordSharedBounds

@Composable
fun ExploreScreen(
    onOpen: (String) -> Unit,
    viewModel: ExploreViewModel = exploreViewModel(),
    onOpenAtlas: () -> Unit = {},
) {
    // No initial value of our own: coming back, the first frame already has the words, so saved state fits.
    val uiState by viewModel.uiState.collectAsState()
    val continents by viewModel.availableContinents.collectAsState()
    val selectedContinent by viewModel.selectedContinent.collectAsState()
    val query by viewModel.query.collectAsState()
    val learnedIds by viewModel.learnedIds.collectAsState()
    var listMode by rememberSaveable { mutableStateOf(false) }
    // Set by "See all" in a country sheet.
    var countryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetCountry by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetLockedId by rememberSaveable { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                ExploreHeader(uiState, listMode, onOpenAtlas) {
                    listMode = it
                    countryFilter = null
                }
            },
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                ExploreTopBar(query, viewModel::setQuery, continents, selectedContinent) { c ->
                    countryFilter = null
                    viewModel.setContinent(c.takeUnless { it == selectedContinent })
                }
                val mapState = rememberSaveableStateHolder()
                // While searching, results take the map's place: on small phones the map and keyboard left no room.
                if (!listMode && query.isBlank()) {
                    mapState.SaveableStateProvider("map") {
                        ExploreMapSection(uiState, selectedContinent) { sheetCountry = it }
                    }
                } else {
                    ExploreList(
                        content = listContent(uiState, query, selectedContinent, countryFilter),
                        learnedIds = learnedIds,
                        onOpen = onOpen,
                        onLocked = { sheetLockedId = it },
                        onClearCountry = { countryFilter = null },
                    )
                }
            }
        }
        ExploreSheetHost(
            uiState = uiState,
            countryIso = sheetCountry,
            lockedId = sheetLockedId,
            onOpen = onOpen,
            onLocked = { sheetLockedId = it },
            onSeeAll = { iso ->
                viewModel.setQuery("")
                viewModel.setContinent(null)
                countryFilter = iso
                listMode = true
                sheetCountry = null
            },
            // A teaser opened from a country sheet goes back to it.
            onDismiss = { if (sheetLockedId != null) sheetLockedId = null else sheetCountry = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExploreHeader(
    uiState: ExploreUiState,
    listMode: Boolean,
    onOpenAtlas: () -> Unit,
    onModeChange: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        // The title stops growing at large font sizes, so it stays on one line beside the toggle.
        val titleScale = (MAX_TITLE_FONT_SCALE / LocalDensity.current.fontScale).coerceAtMost(1f)
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.explore_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontSize = MaterialTheme.typography.headlineSmall.fontSize * titleScale,
                    maxLines = 1,
                )
            },
            actions = { ModeToggle(listMode, onModeChange) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        )
        if (uiState.totalCount > 0) ProgressLine(uiState, onOpenAtlas)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeToggle(
    listMode: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val modes = listOf(false to R.string.explore_mode_map, true to R.string.explore_mode_list)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(end = 16.dp)) {
        modes.forEachIndexed { index, (isList, label) ->
            SegmentedButton(
                selected = listMode == isList,
                onClick = { onChange(isList) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                icon = {},
            ) {
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** The map and the next-unlock row. The map gives up height on short screens so the row stays in view. */
@Composable
private fun ExploreMapSection(
    uiState: ExploreUiState,
    selectedContinent: String?,
    onCountry: (String) -> Unit,
) {
    if (uiState.countryClusters.isEmpty()) {
        ExploreEmptyState()
        return
    }
    val clusters =
        remember(uiState.countryClusters, selectedContinent) {
            uiState.countryClusters.filter {
                selectedContinent == null || ExploreViewModel.label(it.continent) == selectedContinent
            }
        }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val mapHeight = (maxHeight - MapLayout.belowMap).coerceIn(MapLayout.minHeight, MapLayout.maxHeight)
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            ExploreMap(
                clusters = clusters,
                todayIso = uiState.todayIso,
                unlockedCount = uiState.unlockedCount,
                totalCount = uiState.totalCount,
                onClusterClick = { onCountry(it.iso) },
                modifier = Modifier.height(mapHeight),
            )
            uiState.nextUnlock?.let {
                Spacer(Modifier.height(10.dp))
                NextUnlockRow(it)
            }
        }
    }
}

/**
 * The sheet over the screen, if any: the teaser of [lockedId], else the sheet of [countryIso]. A country with a
 * single word skips the country sheet and shows that word's peek or teaser.
 */
@Composable
private fun ExploreSheetHost(
    uiState: ExploreUiState,
    countryIso: String?,
    lockedId: String?,
    onOpen: (String) -> Unit,
    onLocked: (String) -> Unit,
    onSeeAll: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val country = countryIso?.let { uiState.countryWords[it] }
    val locked = lockedId?.let { id -> uiState.lockedWords.map { it.toTeaser() }.firstOrNull { it.key == id } }
    // A country's own teasers ignore the filters, so look there too.
    val teaser =
        locked
            ?: country?.locked?.firstOrNull { it.key == lockedId }
            ?: country?.takeIf { it.unlocked.isEmpty() }?.locked?.singleOrNull()
    val single = country?.takeIf { it.locked.isEmpty() }?.unlocked?.singleOrNull()
    if (teaser == null && country == null) return

    key(teaser?.key ?: country?.iso) {
        ExploreSheet(onDismiss = onDismiss) {
            when {
                teaser != null -> {
                    val launch = uiState.launchDate ?: teaser.unlockDate
                    LockedTeaserContent(teaser, countdownFraction(launch, teaser.unlockDate, teaser.daysUntil))
                }

                single != null -> {
                    UnlockedPeek(single.word, single.unlockDate, onOpen)
                }

                country != null -> {
                    CountrySheet(country, onOpen, { onLocked(it.key) }) { onSeeAll(country.iso) }
                }
            }
        }
    }
}

/** Tells teasers apart without knowing their word: no two words unlock on the same day. */
private val LockedTeaser.key: String get() = unlockDate.toString()

/** What the list shows. */
private data class ListContent(
    val unlocked: List<WordEntry>,
    val locked: List<LockedTeaser>,
    val todayId: String?,
    /** The continent or country the list is narrowed to, shown in the headings. */
    val scope: String?,
    val country: String?,
)

private fun listContent(
    uiState: ExploreUiState,
    query: String,
    selectedContinent: String?,
    countryIso: String?,
): ListContent {
    val country = countryIso?.let { uiState.countryWords[it]?.name }
    val unlocked = uiState.unlockedWords.filter { countryIso == null || it.countryIso == countryIso }
    // Search covers unlocked words only: locked ones are neither shown nor counted.
    val locked =
        if (query.isBlank()) {
            uiState.lockedWords.filter { countryIso == null || it.countryIso == countryIso }.map { it.toTeaser() }
        } else {
            emptyList()
        }
    return ListContent(
        // Today leads. It already is the newest, except once the calendar has wrapped.
        unlocked = unlocked.sortedByDescending { it.id == uiState.todayId },
        locked = locked,
        todayId = uiState.todayId,
        scope = country ?: selectedContinent,
        country = country,
    )
}

@Composable
private fun ExploreList(
    content: ListContent,
    learnedIds: Set<String>,
    onOpen: (String) -> Unit,
    onLocked: (String) -> Unit,
    onClearCountry: () -> Unit,
) {
    if (content.unlocked.isEmpty() && content.locked.isEmpty()) {
        ExploreEmptyState()
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().testTag(EXPLORE_LIST_TAG),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content.country?.let { name ->
            item(key = "country", span = { GridItemSpan(maxLineSpan) }) { CountryFilterChip(name, onClearCountry) }
        }
        if (content.unlocked.isNotEmpty()) {
            item(key = "unlocked", span = { GridItemSpan(maxLineSpan) }) {
                val count = content.unlocked.size
                SectionHeading(
                    content.scope?.let { stringResource(R.string.explore_section_scope_unlocked, it, count) }
                        ?: stringResource(R.string.explore_section_unlocked, count),
                )
            }
            itemsIndexed(
                content.unlocked,
                key = { _, entry -> entry.id },
                span = { _, entry -> GridItemSpan(if (entry.id == content.todayId) maxLineSpan else 1) },
            ) { index, entry ->
                WordCard(
                    entry = entry,
                    isLearned = entry.id in learnedIds,
                    isToday = entry.id == content.todayId,
                    onOpen = onOpen,
                    // Capped: a card far down the list must not wait for all the ones above it.
                    modifier = Modifier.staggeredEntrance(minOf(index, CardWord.MAX_STAGGER), key = entry.id),
                )
            }
        }
        if (content.locked.isNotEmpty()) {
            item(key = "locked", span = { GridItemSpan(maxLineSpan) }) {
                val count = content.locked.size
                SectionHeading(
                    content.scope?.let { stringResource(R.string.explore_section_scope_locked, it, count) }
                        ?: stringResource(R.string.explore_section_locked, count),
                    stringResource(R.string.explore_section_soonest),
                )
            }
            items(content.locked, key = { it.key }) { teaser ->
                LockedWordCard(teaser, { onLocked(it.key) })
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    note: String? = null,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = muted,
        )
        note?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = muted) }
    }
}

@Composable
private fun CountryFilterChip(
    name: String,
    onClear: () -> Unit,
) {
    Box {
        InputChip(
            selected = true,
            onClick = onClear,
            label = { Text(name) },
            trailingIcon = { Icon(Icons.Default.Clear, stringResource(R.string.explore_clear_country)) },
        )
    }
}

@Composable
private fun ExploreEmptyState() {
    Text(
        text = stringResource(R.string.explore_empty),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
    )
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
                .padding(horizontal = 16.dp, vertical = 4.dp),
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
                modifier = Modifier.padding(vertical = 2.dp),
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
@Suppress("LongMethod")
@Composable
private fun WordCard(
    entry: WordEntry,
    isLearned: Boolean,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    isToday: Boolean = false,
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
                .heightIn(min = wordCardHeight())
                .clip(RoundedCornerShape(22.dp))
                .background(colors.brush)
                .clickable(
                    onClick = { onOpen(entry.id) },
                    onClickLabel = openLabel,
                ).padding(14.dp),
    ) {
        CardBadges(flag, isToday)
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
            minLines = 2,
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
private fun ColumnScope.CardBadges(
    flag: String,
    isToday: Boolean,
) {
    Row(
        modifier = Modifier.align(Alignment.End),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isToday) {
            Text(
                text = stringResource(R.string.explore_map_today),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Black,
                modifier =
                    Modifier
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        if (flag.isNotEmpty()) {
            Text(
                text = flag,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier =
                    Modifier
                        .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            )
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

private const val MAX_TITLE_FONT_SCALE = 1f

internal const val EXPLORE_LIST_TAG = "exploreList"

private object MapLayout {
    val minHeight = 200.dp
    val maxHeight = 330.dp

    /** The next-unlock row with its gap and the section's padding. */
    val belowMap = 74.dp
}

private object CardWord {
    const val FIT_CHARS = 11
    const val MAX_STAGGER = 6
}
