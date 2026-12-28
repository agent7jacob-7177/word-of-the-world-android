package com.code7.wordoftheworld.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.domain.DailyWordSelector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class TodayViewModel(
    private val packRepository: PackRepository,
    private val userRepository: UserRepository,
    private val clock: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : ViewModel() {
    sealed interface TodayUiState {
        object Loading : TodayUiState

        data class Error(
            val message: String,
        ) : TodayUiState

        data class Ready(
            val word: com.code7.wordoftheworld.data.pack.Word,
            val isFavorite: Boolean,
            val date: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
        ) : TodayUiState
    }

    private val _uiState = MutableStateFlow<TodayUiState>(TodayUiState.Loading)
    val uiState: StateFlow<TodayUiState> = _uiState
    private val loadedWord = MutableStateFlow<Pair<com.code7.wordoftheworld.data.pack.Word, LocalDate>?>(null)

    init {
        viewModelScope.launch {
            val loaded = packRepository.load()
            if (!loaded && packRepository.pack.value == null) {
                _uiState.value = TodayUiState.Error("Failed to load pack")
                return@launch
            }

            val pack = packRepository.pack.value
            if (pack != null) {
                val today = clock()
                val word = DailyWordSelector.wordFor(pack, today)
                loadedWord.value = word to today
            }
        }

        // Combine loaded word with favorites so emission order does not matter
        viewModelScope.launch {
            combine(
                loadedWord.filterNotNull(),
                userRepository.favorites.onStart { emit(emptySet()) },
            ) { (word, today), favs ->
                TodayUiState.Ready(
                    word = word,
                    isFavorite = favs.contains(word.id),
                    date = today,
                )
            }.collect { ready ->
                _uiState.value = ready
            }
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            val current = _uiState.value
            if (current is TodayUiState.Ready) {
                userRepository.toggleFavorite(current.word.id)
            }
        }
    }
}
