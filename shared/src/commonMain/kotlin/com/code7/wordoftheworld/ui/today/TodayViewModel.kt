package com.code7.wordoftheworld.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.domain.DailyWordSelector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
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
                _uiState.value = TodayUiState.Ready(word, false, today)
            }
        }

        // Observe favorites changes
        viewModelScope.launch {
            userRepository.favorites.collect { favs ->
                val current = _uiState.value
                if (current is TodayUiState.Ready) {
                    _uiState.value = current.copy(isFavorite = favs.contains(current.word.id))
                }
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
