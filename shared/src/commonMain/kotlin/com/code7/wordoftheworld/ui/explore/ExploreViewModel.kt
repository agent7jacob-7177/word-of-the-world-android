@file:Suppress("TooManyFunctions", "LongMethod")

package com.code7.wordoftheworld.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.pack.launchLocalDate
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.domain.ScheduledWord
import com.code7.wordoftheworld.platform.decomposeCanonical
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.reflect.KClass
import kotlin.time.Clock

/**
 * Aggregated UI state for the Explore screen.
 *
 * @property unlockedWords unlocked words, newest first.
 * @property lockedWords locked words, soonest first.
 * @property countryClusters country clusters with unlock info.
 * @property continentProgress per-continent progress.
 * @property nextUnlock the next word to unlock (or null if all unlocked).
 * @property unlockedCount total number of unlocked words.
 * @property totalCount total number of words in the pack.
 * @property unlockedCountries number of unique countries with unlocked words.
 * @property totalCountries number of unique countries in the whole calendar.
 * @property comingWeek locked words unlocking in the next seven days, soonest first; ignores search and filters.
 * @property nextMilestone the next round number of unlocked words (null once all are unlocked).
 * @property todayIso the country (ISO 3166-1 alpha-2) of today's word, for the map's "Today" pin.
 * @property todayId the id of today's word.
 * @property countryWords every country's words by ISO code, for the sheets; ignores search and filters.
 * @property launchDate the pack's first day, for the countdown ring.
 */
data class ExploreUiState(
    val unlockedWords: List<WordEntry> = emptyList(),
    val lockedWords: List<LockedWordEntry> = emptyList(),
    val countryClusters: List<CountryCluster> = emptyList(),
    val continentProgress: List<ContinentProgress> = emptyList(),
    val nextUnlock: NextUnlock? = null,
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val unlockedCountries: Int = 0,
    val filteredUnlockedCount: Int = 0,
    val todayIso: String? = null,
    val totalCountries: Int = 0,
    val comingWeek: List<ComingDay> = emptyList(),
    val nextMilestone: Milestone? = null,
    val todayId: String? = null,
    val countryWords: Map<String, CountryWords> = emptyMap(),
    val launchDate: LocalDate? = null,
) {
    val complete: Boolean get() = totalCount > 0 && unlockedCount >= totalCount
}

/** A day of "Coming this week". Only the country is public before the unlock date. */
data class ComingDay(
    val date: LocalDate,
    val countryIso: String,
    val countryName: String,
)

/** [words] will be unlocked on [date]. */
data class Milestone(
    val words: Int,
    val date: LocalDate,
)

/** A word that is still locked. */
data class LockedWordEntry(
    val word: Word,
    val unlockDate: LocalDate,
    val daysUntilUnlock: Int,
) {
    val id: String get() = word.id
    val wordText: String get() = word.word
    val meaning: String get() = word.meaning
    val languageName: String get() = word.language.name
    val countryName: String get() = word.regions.firstOrNull()?.name ?: ""
    val countryIso: String get() = word.regions.firstOrNull()?.countryIso2 ?: ""
}

/** A cluster of words for a single country. */
data class CountryCluster(
    val iso: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val continent: Continent,
    val totalWords: Int,
    val unlockedWords: Int,
    val unlocked: Boolean,
) {
    val progress: Float
        get() = if (totalWords > 0) unlockedWords.toFloat() / totalWords else 0f
}

/** Per-continent progress. */
data class ContinentProgress(
    val continent: Continent,
    val unlocked: Int,
    val total: Int,
) {
    val progress: Float
        get() = if (total > 0) unlocked.toFloat() / total else 0f
}

/**
 * The next word to unlock.
 *
 * @property beforeLaunch true before the launch date: the schedule wraps, so every word up to today's is unlocked as
 *   a preview (task 551) and this is the word Today shows next; on launch day the calendar restarts from day 1.
 */
data class NextUnlock(
    val word: Word,
    val unlockDate: LocalDate,
    val daysUntil: Int,
    val countryName: String,
    val continent: Continent,
    val beforeLaunch: Boolean = false,
)

class ExploreViewModel(
    private val packRepository: PackRepository,
    private val userRepository: UserRepository,
    private val clock: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _selectedContinent = MutableStateFlow<String?>(null)
    val selectedContinent: StateFlow<String?> = _selectedContinent

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory

    private val _learnedIds = MutableStateFlow(emptySet<String>())
    val learnedIds: StateFlow<Set<String>> = _learnedIds

    val availableContinents: StateFlow<List<String>> =
        packRepository.pack
            .map { pack ->
                pack
                    ?.let { DailyWordSelector.calendar(it, clock()) }
                    ?.map { sw ->
                        // Same label the filter matches on (agent07 review fix: was "North america").
                        label(sw.word.continent)
                    }?.distinct()
                    ?.sorted()
                    ?: emptyList()
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    val availableCategories: StateFlow<List<String>> =
        packRepository.pack
            .map { pack ->
                pack
                    ?.let { DailyWordSelector.calendar(it, clock()) }
                    ?.map { label(it.word.category) }
                    ?.distinct()
                    ?.sorted()
                    ?: emptyList()
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    /**
     * The full explore UI state.
     *
     * Search queries filter unlocked words only.
     * Continent filter applies to both unlocked and locked words.
     */
    val uiState: StateFlow<ExploreUiState> =
        combine(
            packRepository.pack,
            _query,
            _selectedContinent,
            _selectedCategory,
        ) { pack, queryText, continent, category ->
            val packValue = pack ?: return@combine ExploreUiState()
            val today = clock()
            val calendar = DailyWordSelector.calendar(packValue, today)

            // Build unlocked/locked lists
            val unlockedList = calendar.filter { it.unlocked }.map { it.word }.toList()
            val lockedList = calendar.filter { !it.unlocked }.toList()

            // Search only covers unlocked words
            val q = normalize(queryText.trim())
            val filteredUnlockedWords =
                if (q.isNotEmpty()) {
                    unlockedList.filter { word ->
                        val searchable =
                            normalize("${word.word} ${word.transliteration} ${word.meaning} ${word.language.name}")
                        searchable.contains(q)
                    }
                } else {
                    unlockedList
                }

            // Apply continent/category filters to both unlocked and locked
            // continentLabel is the @SerialName (e.g. "Africa"), matching what label() returns
            val continentLabel: String? =
                continent?.let { cont ->
                    // cont is the UI label (e.g. "Africa"); find matching SerialName
                    val matched =
                        Continent.entries
                            .firstOrNull { c -> label(c) == cont }
                    matched?.let { label(it) }
                }

            val filteredUnlocked =
                if (continentLabel != null || category != null) {
                    filteredUnlockedWords.filter { word ->
                        var matches = true
                        if (continentLabel != null && label(word.continent) != continentLabel) {
                            matches = false
                        }
                        if (category != null && label(word.category) != category) {
                            matches = false
                        }
                        matches
                    }
                } else {
                    filteredUnlockedWords
                }

            // Locked words: apply continent filter only (not search)
            val filteredLocked =
                if (continentLabel != null || category != null) {
                    lockedList.filter { sw ->
                        var matches = true
                        if (continentLabel != null && label(sw.word.continent) != continentLabel) {
                            matches = false
                        }
                        if (category != null && label(sw.word.category) != category) {
                            matches = false
                        }
                        matches
                    }
                } else {
                    lockedList
                }

            // Before launch the unlocked words are a preview ahead of their dates, so they show no unlock date.
            val pastUnlockDates =
                calendar.filter { it.unlockDate <= today }.associate { it.word.id to it.unlockDate }

            // Build unlocked entries (newest first = reverse calendar order)
            val unlockedEntries =
                filteredUnlocked
                    .asReversed()
                    .map { word -> WordEntry(word, pastUnlockDates[word.id]) }

            // Build locked entries (soonest first)
            val lockedEntries =
                filteredLocked
                    .sortedBy { it.unlockDate }
                    .map { sw ->
                        val daysUntil =
                            today.daysUntil(sw.unlockDate)
                        LockedWordEntry(sw.word, sw.unlockDate, daysUntil)
                    }

            // Country clusters from ALL words (unlocked + locked)
            val countryMap = mutableMapOf<String, MutableMap<String, ScheduledWord>>()
            for (sw in calendar) {
                val region = sw.word.regions.firstOrNull()
                val iso = region?.countryIso2 ?: continue
                countryMap.getOrPut(iso) { mutableMapOf() }[sw.word.id] = sw
            }

            val countryClusters =
                countryMap
                    .mapValues { (iso, wordsMap) ->
                        val entries = wordsMap.values.toList()
                        val firstEntry = entries.first()
                        val region = firstEntry.word.regions.firstOrNull()
                        val total = entries.size
                        val unlockedCount = entries.count { it.unlocked }
                        CountryCluster(
                            iso = iso,
                            name = region?.name ?: "",
                            lat = region?.lat ?: 0.0,
                            lon = region?.lon ?: 0.0,
                            continent = firstEntry.word.continent,
                            totalWords = total,
                            unlockedWords = unlockedCount,
                            unlocked = unlockedCount == total,
                        )
                    }.values
                    .toList()

            val countryWords =
                countryClusters.associate { cluster ->
                    val words = countryMap.getValue(cluster.iso).values
                    cluster.iso to
                        CountryWords(
                            iso = cluster.iso,
                            name = cluster.name,
                            continent = cluster.continent,
                            unlocked =
                                words
                                    .filter { it.unlocked }
                                    .asReversed()
                                    .map { WordEntry(it.word, pastUnlockDates[it.word.id]) },
                            locked =
                                words
                                    .filter { !it.unlocked }
                                    .map { sw ->
                                        val days =
                                            today.daysUntil(sw.unlockDate)
                                        LockedWordEntry(sw.word, sw.unlockDate, days).toTeaser()
                                    },
                        )
                }

            // Per-continent progress from ALL words
            val continentStats = mutableMapOf<Continent, Pair<Int, Int>>()
            for (sw in calendar) {
                val key = continentStats[sw.word.continent]
                if (key != null) {
                    val unlocked = if (sw.unlocked) 1 else 0
                    val total = key.second + 1
                    continentStats[sw.word.continent] = key.first + unlocked to total
                } else {
                    val unlocked = if (sw.unlocked) 1 else 0
                    continentStats[sw.word.continent] = unlocked to 1
                }
            }

            val continentProgress =
                continentStats
                    .map { (continent, stats) ->
                        ContinentProgress(continent, stats.first, stats.second)
                    }.sortedBy { it.continent.name.lowercase() }

            // Next unlock
            val nextUnlock =
                lockedList
                    .minByOrNull { it.unlockDate }
                    ?.let { sw ->
                        val daysUntil =
                            today.daysUntil(sw.unlockDate)
                        NextUnlock(
                            word = sw.word,
                            unlockDate = sw.unlockDate,
                            daysUntil = daysUntil,
                            countryName =
                                sw.word.regions
                                    .firstOrNull()
                                    ?.name ?: "",
                            continent = sw.word.continent,
                            beforeLaunch = today < packValue.launchLocalDate,
                        )
                    }

            // Counts
            val unlockedCount = calendar.count { it.unlocked }
            val totalCount = calendar.size
            val unlockedCountries =
                calendar
                    .filter { it.unlocked }
                    .mapNotNull {
                        it.word.regions
                            .firstOrNull()
                            ?.countryIso2
                    }.toSet()
                    .size

            val comingWeek =
                calendar
                    .filter { !it.unlocked && it.unlockDate <= today.plus(DAYS_AHEAD, DateTimeUnit.DAY) }
                    .map { sw ->
                        val region =
                            sw.word.regions
                                .firstOrNull()
                        ComingDay(sw.unlockDate, region?.countryIso2.orEmpty(), region?.name.orEmpty())
                    }

            // Every 50 words, then the full calendar. The calendar is in day order, so entry n-1 unlocks the nth word.
            val nextMilestone =
                if (unlockedCount < totalCount) {
                    val words = minOf((unlockedCount / MILESTONE_STEP + 1) * MILESTONE_STEP, totalCount)
                    Milestone(words, calendar[words - 1].unlockDate)
                } else {
                    null
                }

            val todayWord = DailyWordSelector.wordFor(packValue, today)

            ExploreUiState(
                todayId = todayWord.id,
                countryWords = countryWords,
                launchDate = packValue.launchLocalDate,
                totalCountries = countryClusters.size,
                comingWeek = comingWeek,
                nextMilestone = nextMilestone,
                unlockedWords = unlockedEntries,
                lockedWords = lockedEntries,
                countryClusters = countryClusters,
                continentProgress = continentProgress,
                nextUnlock = nextUnlock,
                unlockedCount = unlockedCount,
                totalCount = totalCount,
                unlockedCountries = unlockedCountries,
                filteredUnlockedCount = filteredUnlocked.size,
                todayIso =
                    todayWord
                        .regions
                        .firstOrNull()
                        ?.countryIso2,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ExploreUiState(),
        )

    init {
        viewModelScope.launch {
            userRepository.learned.collect { learned ->
                _learnedIds.value = learned
            }
        }
    }

    fun setQuery(newQuery: String) {
        _query.value = newQuery
    }

    fun setContinent(continent: String?) {
        _selectedContinent.value = continent
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
    }

    companion object {
        /** The Combining Diacritical Marks block. */
        private val COMBINING_MARKS = '\u0300'..'\u036F'

        private const val DAYS_AHEAD = 7L
        private const val MILESTONE_STEP = 50

        /** The pack's own spelling (the enum's @SerialName), e.g. "Europe", "nature". */
        fun label(value: Continent): String =
            kotlinx.serialization.json.Json
                .encodeToString(
                    com.code7.wordoftheworld.data.pack.Continent
                        .serializer(),
                    value,
                ).trim('\"')

        fun label(value: com.code7.wordoftheworld.data.pack.Category): String =
            kotlinx.serialization.json.Json
                .encodeToString(
                    com.code7.wordoftheworld.data.pack.Category
                        .serializer(),
                    value,
                ).trim('\"')

        fun normalize(text: String): String {
            val normalized = decomposeCanonical(text)
            // Drops the Combining Diacritical Marks block (U+0300..U+036F), as \p{InCombiningDiacriticalMarks} did.
            return normalized.lowercase().filterNot { it in COMBINING_MARKS }
        }
    }
}

/** A simple data class wrapping a Word for the explore list. */
data class WordEntry(
    val word: Word,
    /** The day it unlocked; null when that day has not come yet (before launch). */
    val unlockDate: LocalDate? = null,
) {
    val id: String get() = word.id
    val wordText: String get() = word.word
    val meaning: String get() = word.meaning
    val languageName: String get() = word.language.name
    val countryName: String get() = word.regions.firstOrNull()?.name ?: ""
    val countryIso: String get() = word.regions.firstOrNull()?.countryIso2 ?: ""
}

/** Factory for [ExploreViewModel], following the pattern of other screen factories. */
class ExploreViewModelFactory(
    private val container: com.code7.wordoftheworld.AppContainer,
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(
        modelClass: KClass<T>,
        extras: CreationExtras,
    ): T =
        ExploreViewModel(
            packRepository = container.packRepository,
            userRepository = container.userRepository,
        ) as T
}
