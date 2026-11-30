package com.code7.wordoftheworld.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.domain.DailyWordSelector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalDate

class ExploreViewModel(
    private val packRepository: PackRepository,
    private val clock: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _selectedContinent = MutableStateFlow<String?>(null)
    val selectedContinent: StateFlow<String?> = _selectedContinent

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory

    val availableContinents: StateFlow<List<String>> =
        packRepository.pack
            .map { pack ->
                pack
                    ?.let { DailyWordSelector.pastWords(it, clock()) }
                    ?.map { label(it.continent) }
                    ?.distinct()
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
                    ?.let { DailyWordSelector.pastWords(it, clock()) }
                    ?.map { label(it.category) }
                    ?.distinct()
                    ?.sorted()
                    ?: emptyList()
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    val words: StateFlow<List<WordEntry>> =
        combine(
            packRepository.pack,
            _query,
            _selectedContinent,
            _selectedCategory,
        ) { pack, queryText, continent, category ->
            val packValue = pack ?: return@combine emptyList()
            val today = clock()
            val allWords = DailyWordSelector.pastWords(packValue, today)

            val q = normalize(queryText.trim())

            allWords
                .filter { word ->
                    // Query filter
                    if (q.isNotEmpty()) {
                        val searchable =
                            normalize(
                                "${word.word} ${word.transliteration} ${word.meaning} ${word.language.name}",
                            )
                        if (!searchable.contains(q)) return@filter false
                    }
                    // Continent filter
                    if (continent != null && continent != label(word.continent)) return@filter false
                    // Category filter
                    if (category != null && category != label(word.category)) return@filter false
                    true
                }.map { word ->
                    WordEntry(word)
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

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
        /** The pack's own spelling (the enum's @SerialName), e.g. "Europe", "nature". */
        fun label(value: com.code7.wordoftheworld.data.pack.Continent): String =
            kotlinx.serialization.json.Json
                .encodeToString(
                    com.code7.wordoftheworld.data.pack.Continent
                        .serializer(),
                    value,
                ).trim('"')

        fun label(value: com.code7.wordoftheworld.data.pack.Category): String =
            kotlinx.serialization.json.Json
                .encodeToString(
                    com.code7.wordoftheworld.data.pack.Category
                        .serializer(),
                    value,
                ).trim('"')

        fun normalize(text: String): String {
            val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
            return normalized.lowercase().replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        }
    }
}

/** A simple data class wrapping a [Word] for the explore list. */
data class WordEntry(
    val word: com.code7.wordoftheworld.data.pack.Word,
) {
    val id: String get() = word.id
    val wordText: String get() = word.word
    val meaning: String get() = word.meaning
    val languageName: String get() = word.language.name
    val countryName: String get() = word.regions.firstOrNull()?.name ?: ""
}

/** Factory for [ExploreViewModel], following the pattern of other screen factories. */
class ExploreViewModelFactory(
    private val container: com.code7.wordoftheworld.AppContainer,
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
        ExploreViewModel(
            packRepository = container.packRepository,
        ) as T
}
