@file:Suppress("TooManyFunctions", "TopLevelPropertyNaming")

package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.appContainer
import com.code7.wordoftheworld.appContainerOrNull
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.platform.screenHeightDp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.a11y_clear_search
import com.code7.wordoftheworld.resources.a11y_open_word
import com.code7.wordoftheworld.resources.a11y_search
import com.code7.wordoftheworld.resources.explore_chip_all
import com.code7.wordoftheworld.resources.explore_chip_north_america
import com.code7.wordoftheworld.resources.explore_chip_south_america
import com.code7.wordoftheworld.resources.explore_clear_country
import com.code7.wordoftheworld.resources.explore_coach_body
import com.code7.wordoftheworld.resources.explore_coach_dismiss
import com.code7.wordoftheworld.resources.explore_coach_title
import com.code7.wordoftheworld.resources.explore_empty
import com.code7.wordoftheworld.resources.explore_learned_badge
import com.code7.wordoftheworld.resources.explore_map_today
import com.code7.wordoftheworld.resources.explore_mode_list
import com.code7.wordoftheworld.resources.explore_mode_map
import com.code7.wordoftheworld.resources.explore_result_for
import com.code7.wordoftheworld.resources.explore_result_matches
import com.code7.wordoftheworld.resources.explore_search_locked_note
import com.code7.wordoftheworld.resources.explore_search_unlocked
import com.code7.wordoftheworld.resources.explore_section_greyed_soonest
import com.code7.wordoftheworld.resources.explore_section_locked
import com.code7.wordoftheworld.resources.explore_section_scope_locked
import com.code7.wordoftheworld.resources.explore_section_scope_unlocked
import com.code7.wordoftheworld.resources.explore_section_soonest
import com.code7.wordoftheworld.resources.explore_section_unlocked
import com.code7.wordoftheworld.resources.explore_title
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.components.fitScale
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.navigation.LocalNavLayout
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.word.wordSharedBounds
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Suppress("LongMethod")
@Composable
fun ExploreScreen(
    onOpen: (String) -> Unit,
    viewModel: ExploreViewModel = exploreViewModel(),
    onOpenAtlas: () -> Unit = {},
    // Null leaves the coach mark out.
    settings: SettingsRepository? = appSettings(),
    selectedWordId: String? = null,
) {
    // No initial value of our own: coming back, the first frame already has the words, so saved state fits.
    val uiState by viewModel.uiState.collectAsState()
    val selectedContinent by viewModel.selectedContinent.collectAsState()
    val query by viewModel.query.collectAsState()
    val learnedIds by viewModel.learnedIds.collectAsState()
    val dismissCoach = coachDismisser(settings)
    var listMode by rememberSaveable { mutableStateOf(selectedWordId != null) }
    // Set by "See all" in a country sheet.
    var countryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetCountry by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetLockedId by rememberSaveable { mutableStateOf<String?>(null) }
    val pane = explorePaneFor(LocalNavLayout.current)
    val feedback = LocalTouchFeedback.current
    val openWord: (String) -> Unit = {
        feedback.play(FeedbackEvent.WORD_OPENED)
        onOpen(it)
    }
    val lockedWord: (String) -> Unit = {
        feedback.play(FeedbackEvent.WORD_LOCKED)
        sheetLockedId = it
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExploreContent(
            uiState = uiState,
            selectedContinent = selectedContinent,
            query = query,
            learnedIds = learnedIds,
            listMode = listMode,
            countryFilter = countryFilter,
            selectedWordId = selectedWordId,
            dismissCoach = dismissCoach,
            onModeChange = {
                listMode = it
                countryFilter = null
            },
            onQueryChange = viewModel::setQuery,
            onContinentChange = { c ->
                feedback.play(FeedbackEvent.SELECT)
                countryFilter = null
                // Tapping the selected chip again, or "All", clears the filter.
                viewModel.setContinent(c.takeUnless { it == selectedContinent })
            },
            onOpenAtlas = onOpenAtlas,
            onCountry = { iso ->
                // A pin, by touch or by a screen reader's action, counts as a tap on its words.
                val hasUnlocked = uiState.countryWords[iso]?.unlocked?.isNotEmpty() == true
                feedback.play(if (hasUnlocked) FeedbackEvent.WORD_OPENED else FeedbackEvent.WORD_LOCKED)
                sheetCountry = iso
            },
            onOpen = openWord,
            onLocked = lockedWord,
            onClearCountry = {
                feedback.play(FeedbackEvent.SELECT)
                countryFilter = null
            },
        )
        ExploreSheetHost(
            uiState = uiState,
            countryIso = sheetCountry,
            lockedId = sheetLockedId,
            onOpen = { id ->
                if (pane != ExplorePane.Navigate) {
                    sheetLockedId = null
                    sheetCountry = null
                }
                openWord(id)
            },
            onLocked = lockedWord,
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

@Composable
private fun ExploreContent(
    uiState: ExploreUiState,
    selectedContinent: String?,
    query: String,
    learnedIds: Set<String>,
    listMode: Boolean,
    countryFilter: String?,
    selectedWordId: String?,
    dismissCoach: (() -> Unit)?,
    onModeChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onContinentChange: (String?) -> Unit,
    onOpenAtlas: () -> Unit,
    onCountry: (String) -> Unit,
    onOpen: (String) -> Unit,
    onLocked: (String) -> Unit,
    onClearCountry: () -> Unit,
) {
    // The header is part of the content, so that it can scroll away; it brings its own status bar inset.
    Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0)) { innerPadding ->
        CollapsingHeader(
            modifier = Modifier.fillMaxSize().padding(innerPadding).contentWidth(ContentWidth.Wide),
            header = {
                ExploreHeader(uiState, listMode, onOpenAtlas, onModeChange)
                ExploreSearch(query, uiState.unlockedCount, onQueryChange)
                ContinentChips(uiState.continentProgress, selectedContinent, onContinentChange)
            },
        ) {
            val mapState = rememberSaveableStateHolder()
            // While searching, results take the map's place: on small phones the map and keyboard left no room.
            if (!listMode && query.isBlank()) {
                mapState.SaveableStateProvider("map") {
                    ExploreMapSection(uiState, selectedContinent, dismissCoach, onCountry)
                }
            } else {
                ExploreList(
                    content = listContent(uiState, query, selectedContinent, countryFilter),
                    learnedIds = learnedIds,
                    selectedWordId = selectedWordId,
                    onOpen = onOpen,
                    onLocked = onLocked,
                    onClearCountry = onClearCountry,
                )
            }
        }
    }
}

/** Dismisses the coach mark for good, or null when it is not to be shown. */
@Composable
private fun coachDismisser(settings: SettingsRepository?): (() -> Unit)? {
    // Null until read, so a mark already dismissed never flashes up.
    val seen by remember(settings) { settings?.exploreCoachSeen ?: emptyFlow() }
        .collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = { scope.launch { settings?.setExploreCoachSeen() } }
    return dismiss.takeIf { seen == false }
}

/**
 * [header] above [content]. When the header would take much of the height (large fonts, small phones), it
 * scrolls away with the content and comes back once the content is at its top again. Otherwise it stays put.
 */
@Composable
private fun CollapsingHeader(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var offset by rememberSaveable { mutableFloatStateOf(0f) }
    // How far the header may move up, in px; 0 while it is pinned. Set when measured.
    val range = remember { mutableIntStateOf(0) }
    val connection =
        remember {
            object : NestedScrollConnection {
                private fun moveBy(delta: Float): Offset {
                    val old = offset.coerceIn(-range.intValue.toFloat(), 0f)
                    offset = (old + delta).coerceIn(-range.intValue.toFloat(), 0f)
                    return Offset(0f, offset - old)
                }

                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset = if (available.y < 0) moveBy(available.y) else Offset.Zero

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset = if (available.y > 0) moveBy(available.y) else Offset.Zero
            }
        }
    Layout(
        contents = listOf(header, content),
        // The scrollable takes drags that nothing inside takes, e.g. on the header: the map keeps its own for panning.
        modifier =
            modifier
                .clipToBounds()
                .nestedScroll(connection)
                .scrollable(rememberScrollableState { 0f }, Orientation.Vertical),
    ) { (headerParts, contentParts), constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val top = headerParts.map { it.measure(loose) }
        val headerHeight = top.sumOf { it.height }
        range.intValue = if (headerHeight > constraints.maxHeight * MAX_PINNED_HEADER) headerHeight else 0
        val shift = offset.roundToInt().coerceIn(-range.intValue, 0)
        val height = (constraints.maxHeight - headerHeight - shift).coerceAtLeast(0)
        val body = contentParts.map { it.measure(constraints.copy(minHeight = 0, maxHeight = height)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = shift
            top.forEach {
                it.place(0, y)
                y += it.height
            }
            body.forEach { it.place(0, y) }
        }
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
            // The app's own Scaffold already pads for the status bar.
            windowInsets = WindowInsets(0),
            title = {
                Text(
                    text = stringResource(Res.string.explore_title),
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
    val modes = listOf(false to Res.string.explore_mode_map, true to Res.string.explore_mode_list)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(end = 16.dp)) {
        modes.forEachIndexed { index, (isList, label) ->
            SegmentedButton(
                selected = listMode == isList,
                onClick = { onChange(isList) },
                modifier = Modifier.testTag(if (isList) "explore-mode-list" else "explore-mode-map"),
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                icon = {},
            ) {
                // Capped too, or at large font sizes on narrow phones the toggle cuts off the title.
                val style = MaterialTheme.typography.labelLarge
                val scale = (MAX_TOGGLE_FONT_SCALE / LocalDensity.current.fontScale).coerceAtMost(1f)
                Text(stringResource(label), style = style, fontSize = style.fontSize * scale, maxLines = 1)
            }
        }
    }
}

/** The map and the next-unlock row. The map gives up height on short screens so the row stays in view. */
@Composable
private fun ExploreMapSection(
    uiState: ExploreUiState,
    selectedContinent: String?,
    /** Set while the coach mark is to be shown. */
    onDismissCoach: (() -> Unit)?,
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
            var todayPin by remember { mutableStateOf<Offset?>(null) }
            // Once every word is unlocked there are no hollow pins left to explain.
            val dismiss = onDismissCoach?.takeIf { uiState.nextUnlock != null }
            CoachOverMap(
                pin = todayPin,
                mapHeight = mapHeight,
                coach = dismiss?.let { { arrow -> CoachMark(uiState.totalCount, arrow, it) } },
            ) {
                ExploreMap(
                    clusters = clusters,
                    todayIso = uiState.todayIso,
                    unlockedCount = uiState.unlockedCount,
                    totalCount = uiState.totalCount,
                    onClusterClick = { onCountry(it.iso) },
                    modifier = Modifier.height(mapHeight),
                    onTodayPin = { todayPin = it },
                )
            }
            uiState.nextUnlock?.let {
                Spacer(Modifier.height(10.dp))
                NextUnlockRow(it)
            }
        }
    }
}

/**
 * [coach] over [map], just under today's [pin] with its arrow on it. Where there is no room below the pin it
 * moves up and drops the arrow; a mark taller than the map (large fonts) makes the page scroll instead.
 */
@Composable
private fun CoachOverMap(
    pin: Offset?,
    mapHeight: Dp,
    coach: (@Composable (arrowX: Float?) -> Unit)?,
    map: @Composable () -> Unit,
) {
    var arrowFits by remember { mutableStateOf(false) }
    var left by remember { mutableIntStateOf(0) }
    val inset = with(LocalDensity.current) { Coach.sideInset.roundToPx() }
    Layout(
        contents =
            listOf(map, { if (coach != null) coach(pin?.takeIf { arrowFits }?.let { it.x - left }) }),
    ) { (mapParts, coachParts), constraints ->
        val base = mapParts.first().measure(constraints)
        val width = base.width
        val markWidth = (width - inset * 2).coerceIn(0, Coach.maxWidth.roundToPx())
        val mark = coachParts.firstOrNull()?.measure(Constraints.fixedWidth(markWidth))
        // Centred on the pin, within the side insets; a mark as wide as the map allows starts at the inset.
        val centred = (pin?.x?.roundToInt() ?: (width / 2)) - markWidth / 2
        left = centred.coerceIn(inset, (width - inset - markWidth).coerceAtLeast(inset))
        val height = mapHeight.roundToPx()
        var top = 0
        if (mark != null) {
            val below = pin?.let { it.y.roundToInt() + Coach.pinGap.roundToPx() }
            val lowest = (height - mark.height - Coach.bottomGap.roundToPx()).coerceAtLeast(0)
            val fitsBelow = below != null && below >= 0 && below + mark.height <= height
            top = if (fitsBelow) checkNotNull(below) else lowest
            arrowFits = fitsBelow && checkNotNull(pin).x in 0f..width.toFloat()
        }
        layout(base.width, maxOf(base.height, top + (mark?.height ?: 0))) {
            base.place(0, 0)
            mark?.place(left, top)
        }
    }
}

/** The one-time first-day hint. [arrowX] is where its arrow points, from its left edge; null for none. */
@Composable
private fun CoachMark(
    totalCount: Int,
    arrowX: Float?,
    onDismiss: () -> Unit,
) {
    val color = MaterialTheme.colorScheme.primary
    val onColor = MaterialTheme.colorScheme.onPrimary
    Column(
        modifier =
            Modifier
                .testTag(EXPLORE_COACH_TAG)
                .drawBehind {
                    arrowX?.let {
                        val half = Coach.arrow.toPx()
                        val x = it.coerceIn(half * 2, (size.width - half * 2).coerceAtLeast(half * 2))
                        val path =
                            Path().apply {
                                moveTo(x - half, 0f)
                                lineTo(x, -half)
                                lineTo(x + half, 0f)
                                close()
                            }
                        drawPath(path, color)
                    }
                }.background(color, RoundedCornerShape(18.dp))
                // Taps on the mark must not reach the pins under it.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(start = 14.dp, end = 14.dp, top = 10.dp),
    ) {
        Text(
            text = pluralStringResource(Res.plurals.explore_coach_title, totalCount, totalCount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = onColor,
        )
        Text(
            text = stringResource(Res.string.explore_coach_body),
            style = MaterialTheme.typography.bodySmall,
            color = onColor,
            modifier = Modifier.padding(top = 3.dp),
        )
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("explore-coach-dismiss"),
            colors =
                ButtonDefaults.textButtonColors(
                    containerColor = onColor.copy(alpha = Coach.BUTTON_ALPHA),
                    contentColor = onColor,
                ),
        ) {
            Text(stringResource(Res.string.explore_coach_dismiss), fontWeight = FontWeight.ExtraBold)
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
    /** The search text, trimmed; null when not searching. */
    val search: String?,
    /** Whether the search has locked words to leave out. */
    val someLocked: Boolean,
    val byContinent: Boolean,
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
        search = query.trim().ifEmpty { null },
        someLocked = uiState.unlockedCount < uiState.totalCount,
        byContinent = country == null && selectedContinent != null,
    )
}

@Composable
private fun ExploreList(
    content: ListContent,
    learnedIds: Set<String>,
    selectedWordId: String?,
    onOpen: (String) -> Unit,
    onLocked: (String) -> Unit,
    onClearCountry: () -> Unit,
) {
    // A search with no hits still says so in its result line, with the note on locked words.
    if (content.search == null && content.unlocked.isEmpty() && content.locked.isEmpty()) {
        ExploreEmptyState()
        return
    }
    // A new filter starts at the top. A grid keeps its first item by key, and "locked" heads every filter, so a
    // shared state would open with the unlocked words above the top.
    val gridState =
        rememberSaveable(content.scope, content.country, content.search, saver = LazyGridState.Saver) {
            LazyGridState()
        }
    TickWhileDragging(gridState)
    val hasBottomPanel =
        explorePaneFor(LocalNavLayout.current) == ExplorePane.BottomSheet && selectedWordId != null
    val bottomPadding = if (hasBottomPanel) (screenHeightDp() / 2).dp else 12.dp
    ScrollToSelectedWord(gridState, content, selectedWordId, bottomPadding.takeIf { hasBottomPanel })
    LazyVerticalGrid(
        state = gridState,
        columns = WordGridCells,
        modifier = Modifier.fillMaxSize().testTag(EXPLORE_LIST_TAG),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content.country?.let { name ->
            item(key = "country", span = { GridItemSpan(maxLineSpan) }) { CountryFilterChip(name, onClearCountry) }
        }
        content.search?.let { text ->
            item(key = "result", span = { GridItemSpan(maxLineSpan) }) { ResultLine(content.unlocked.size, text) }
        }
        unlockedSection(content, learnedIds, selectedWordId, onOpen)
        lockedSection(content, onLocked)
        if (content.search != null && content.someLocked) {
            item(key = "lockedNote", span = { GridItemSpan(maxLineSpan) }) { LockedNote() }
        }
    }
}

/** `TICK` whenever the first visible row changes while the finger drags the list; flings and app scrolls are silent. */
@Composable
private fun TickWhileDragging(gridState: LazyGridState) {
    val feedback by rememberUpdatedState(LocalTouchFeedback.current)
    LaunchedEffect(gridState) {
        var dragging = false
        launch {
            gridState.interactionSource.interactions.collect {
                when (it) {
                    is DragInteraction.Start -> dragging = true
                    is DragInteraction.Stop, is DragInteraction.Cancel -> dragging = false
                }
            }
        }
        var last = gridState.firstVisibleItemIndex
        snapshotFlow { gridState.firstVisibleItemIndex }.collect {
            if (dragging && it != last) feedback.play(FeedbackEvent.TICK)
            last = it
        }
    }
}

@Composable
private fun ScrollToSelectedWord(
    gridState: LazyGridState,
    content: ListContent,
    selectedWordId: String?,
    bottomPanelHeight: Dp?,
) {
    val obscuredPx = with(LocalDensity.current) { bottomPanelHeight?.roundToPx() ?: 0 }
    LaunchedEffect(selectedWordId, content.unlocked, obscuredPx) {
        val id = selectedWordId ?: return@LaunchedEffect
        val wordIndex = content.unlocked.indexOfFirst { it.id == id }
        if (wordIndex < 0) return@LaunchedEffect
        val headerItems = (if (content.country != null) 1 else 0) + 1
        val itemIndex = headerItems + wordIndex
        val visibleLimit = gridState.layoutInfo.viewportSize.height - obscuredPx
        val visible =
            gridState.layoutInfo.visibleItemsInfo.any {
                it.index == itemIndex && it.offset.y >= 0 && it.offset.y + it.size.height <= visibleLimit
            }
        if (!visible) gridState.scrollToItem(itemIndex)
    }
}

private fun LazyGridScope.unlockedSection(
    content: ListContent,
    learnedIds: Set<String>,
    selectedWordId: String?,
    onOpen: (String) -> Unit,
) {
    if (content.search == null && content.unlocked.isNotEmpty()) {
        item(key = "unlocked", span = { GridItemSpan(maxLineSpan) }) {
            val count = content.unlocked.size
            SectionHeading(
                content.scope?.let { stringResource(Res.string.explore_section_scope_unlocked, it, count) }
                    ?: stringResource(Res.string.explore_section_unlocked, count),
            )
        }
    }
    if (content.unlocked.isNotEmpty()) {
        itemsIndexed(
            content.unlocked,
            key = { _, entry -> entry.id },
            span = { _, entry -> GridItemSpan(if (entry.id == content.todayId) maxLineSpan else 1) },
        ) { index, entry ->
            WordCard(
                entry = entry,
                isLearned = entry.id in learnedIds,
                onOpen = onOpen,
                // Capped: a card far down the list must not wait for all the ones above it.
                modifier =
                    Modifier
                        .testTag("explore-word-$index")
                        .staggeredEntrance(minOf(index, CardWord.MAX_STAGGER), key = entry.id),
                isToday = entry.id == content.todayId,
                selectedWordId = selectedWordId,
            )
        }
    }
}

private fun LazyGridScope.lockedSection(
    content: ListContent,
    onLocked: (String) -> Unit,
) {
    if (content.locked.isNotEmpty()) {
        item(key = "locked", span = { GridItemSpan(maxLineSpan) }) {
            val count = content.locked.size
            SectionHeading(
                content.scope?.let { stringResource(Res.string.explore_section_scope_locked, it, count) }
                    ?: stringResource(Res.string.explore_section_locked, count),
                stringResource(
                    if (content.byContinent) {
                        Res.string.explore_section_greyed_soonest
                    } else {
                        Res.string.explore_section_soonest
                    },
                ),
            )
        }
        itemsIndexed(content.locked, key = { _, teaser -> teaser.key }) { index, teaser ->
            LockedWordCard(teaser, { onLocked(it.key) }, Modifier.testTag("explore-locked-$index"))
        }
    }
}

/** "2 unlocked matches for “tree”". Locked words are never counted. */
@Composable
private fun ResultLine(
    count: Int,
    query: String,
) {
    val matches = pluralStringResource(Res.plurals.explore_result_matches, count, count)
    val line = stringResource(Res.string.explore_result_for, matches, query)
    val strong = SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    Text(
        text =
            buildAnnotatedString {
                append(line)
                val start = line.indexOf(matches)
                if (start >= 0) addStyle(strong, start, start + matches.length)
            },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun LockedNote() {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Default.Lock, null, tint = muted, modifier = Modifier.padding(top = 1.dp).size(16.dp))
        Text(
            stringResource(Res.string.explore_search_locked_note),
            style = MaterialTheme.typography.bodySmall,
            color = muted,
        )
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
            trailingIcon = { Icon(Icons.Default.Clear, stringResource(Res.string.explore_clear_country)) },
        )
    }
}

@Composable
private fun ExploreEmptyState() {
    Text(
        text = stringResource(Res.string.explore_empty),
        style = MaterialTheme.typography.bodyMedium,
        // Scrollable, so that a header which has scrolled away can still be pulled back.
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    )
}

@Composable
private fun ExploreSearch(
    query: String,
    unlockedCount: Int,
    onQueryChange: (String) -> Unit,
) {
    // No fixed height: the field grows with the font, and a long placeholder wraps instead of being cut off.
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).testTag("explore-search"),
        textStyle = MaterialTheme.typography.bodyMedium,
        placeholder = {
            Text(
                text = pluralStringResource(Res.plurals.explore_search_unlocked, unlockedCount, unlockedCount),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        leadingIcon = { Icon(Icons.Default.Search, stringResource(Res.string.a11y_search)) },
        trailingIcon =
            if (query.isEmpty()) {
                // No slot at all while empty, which leaves the placeholder room on narrow phones.
                null
            } else {
                {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.testTag("explore-search-clear")) {
                        Icon(Icons.Default.Clear, stringResource(Res.string.a11y_clear_search))
                    }
                }
            },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
            ),
    )
}

/** "All" and one chip per continent, largest first. Word totals show while a continent is selected. */
@Composable
private fun ContinentChips(
    continents: List<ContinentProgress>,
    selectedContinent: String?,
    onClick: (String?) -> Unit,
) {
    if (continents.isEmpty()) return
    val sorted = remember(continents) { continents.sortedByDescending { it.total } }
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            FilterChip(
                selected = selectedContinent == null,
                onClick = { onClick(null) },
                modifier = Modifier.testTag("explore-chip-all"),
                label = { ChipText(stringResource(Res.string.explore_chip_all)) },
                colors = chipColors(),
            )
        }
        items(sorted, key = { it.continent }) { progress ->
            val name = ExploreViewModel.label(progress.continent)
            val selected = name == selectedContinent
            val shortName =
                when (progress.continent) {
                    Continent.NORTH_AMERICA -> stringResource(Res.string.explore_chip_north_america)
                    Continent.SOUTH_AMERICA -> stringResource(Res.string.explore_chip_south_america)
                    else -> name
                }
            FilterChip(
                selected = selected,
                onClick = { onClick(name) },
                modifier = Modifier.testTag("explore-chip-${progress.continent.name.lowercase().replace('_', '-')}"),
                colors = chipColors(),
                leadingIcon = {
                    Box(Modifier.size(9.dp).background(ContinentPalette.of(progress.continent).accent, CircleShape))
                },
                label = {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        // TalkBack gets the full name.
                        ChipText(shortName, Modifier.alignByBaseline().semantics { contentDescription = name })
                        if (selectedContinent != null) {
                            Text(
                                text = progress.total.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.alignByBaseline(),
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun chipColors() =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

@Composable
private fun ChipText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = modifier)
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
    selectedWordId: String? = null,
) {
    val isSelected = entry.id == selectedWordId
    val colors = ContinentPalette.of(entry.word.continent)
    val containerBrush =
        if (isSelected) SolidColor(MaterialTheme.colorScheme.secondaryContainer) else colors.brush
    val titleColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else Color.White
    val subtitleColor = titleColor.copy(alpha = CardWord.SUBTITLE_ALPHA)
    val meaningColor = titleColor.copy(alpha = CardWord.MEANING_ALPHA)
    val countryIso =
        entry.word.regions
            .firstOrNull()
            ?.countryIso2 ?: ""
    val flag = flagEmoji(countryIso)
    val openLabel = stringResource(Res.string.a11y_open_word)

    Column(
        modifier =
            modifier
                .wordSharedBounds(entry.id)
                .fillMaxWidth()
                .heightIn(min = wordCardHeight())
                .clip(RoundedCornerShape(22.dp))
                .background(containerBrush)
                .clickable(
                    onClick = { onOpen(entry.id) },
                    onClickLabel = openLabel,
                ).padding(14.dp),
    ) {
        CardBadges(flag, isToday, isSelected)
        // Word text inline
        Text(
            text = entry.wordText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp * fitScale(entry.wordText, CardWord.FIT_CHARS),
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // Language text inline
        Text(
            text = entry.languageName,
            style = MaterialTheme.typography.labelSmall,
            color = subtitleColor,
            modifier = Modifier.padding(top = 2.dp),
        )
        // Meaning text inline
        Text(
            text = entry.meaning,
            style = MaterialTheme.typography.labelMedium,
            color = meaningColor,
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
                    text = "\u2713 ${stringResource(Res.string.explore_learned_badge)}",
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
    isSelected: Boolean = false,
) {
    Row(
        modifier = Modifier.align(Alignment.End),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isToday) {
            Text(
                text = stringResource(Res.string.explore_map_today),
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
            val badgeBg =
                if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = CardWord.SELECTED_BADGE_ALPHA)
                } else {
                    Color.White.copy(alpha = CardWord.BADGE_ALPHA)
                }
            Text(
                text = flag,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else Color.White,
                modifier =
                    Modifier
                        .background(badgeBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun appSettings(): SettingsRepository? = appContainerOrNull()?.settingsRepository

@Composable
fun exploreViewModel(): ExploreViewModel =
    androidx.lifecycle.viewmodel.compose.viewModel(
        factory = ExploreViewModelFactory(appContainer()),
    )

/** Two cards across on phones, as many as fit at [CardWord.MinWideWidth] on wider screens. */
private object WordGridCells : GridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): List<Int> {
        val fitting = (availableSize + spacing) / (CardWord.MinWideWidth.roundToPx() + spacing)
        val columns = if (availableSize < CardWord.WideGrid.roundToPx()) 2 else fitting
        val cells = availableSize - spacing * (columns - 1)
        return List(columns) { cells / columns + if (it < cells % columns) 1 else 0 }
    }
}

private const val MAX_TITLE_FONT_SCALE = 1f
private const val MAX_TOGGLE_FONT_SCALE = 1.3f

/** A header taller than this share of the screen scrolls away. */
private const val MAX_PINNED_HEADER = 0.45f

internal const val EXPLORE_LIST_TAG = "exploreList"

private object MapLayout {
    val minHeight = 200.dp
    val maxHeight = 330.dp

    /** The next-unlock row with its gap and the section's padding. */
    val belowMap = 74.dp
}

internal const val EXPLORE_COACH_TAG = "exploreCoach"

private object Coach {
    val sideInset = 24.dp
    val maxWidth = 400.dp
    val pinGap = 15.dp
    val bottomGap = 8.dp
    val arrow = 8.dp
    const val BUTTON_ALPHA = 0.18f
}

private object CardWord {
    const val FIT_CHARS = 11
    const val MAX_STAGGER = 6
    const val SUBTITLE_ALPHA = 0.85f
    const val MEANING_ALPHA = 0.95f
    const val BADGE_ALPHA = 0.22f
    const val SELECTED_BADGE_ALPHA = 0.12f
    val WideGrid = 560.dp
    val MinWideWidth = 180.dp
}
