package com.code7.wordoftheworld.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.user.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

data class FavoritesEntry(
    val word: Word,
    val addedAt: Long,
)

class FavoritesViewModel(
    private val packRepository: PackRepository,
    private val userRepository: UserRepository,
) : ViewModel() {
    val favorites: StateFlow<List<FavoritesEntry>> =
        combine(
            userRepository.favorites,
            packRepository.pack,
        ) { favIds, pack ->
            if (favIds.isEmpty() || pack == null) {
                emptyList()
            } else {
                val wordMap = pack.words.associateBy { it.id }
                favIds
                    .mapNotNull { id ->
                        val word = wordMap[id] ?: return@mapNotNull null
                        FavoritesEntry(word, 0)
                    }.sortedByDescending { it.word.id }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            userRepository.toggleFavorite(id)
        }
    }
}

class FavoritesViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(
        modelClass: KClass<T>,
        extras: CreationExtras,
    ): T =
        FavoritesViewModel(
            packRepository = container.packRepository,
            userRepository = container.userRepository,
        ) as T
}
