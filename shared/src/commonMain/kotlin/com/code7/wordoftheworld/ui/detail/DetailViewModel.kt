package com.code7.wordoftheworld.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.domain.PronunciationChooser
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.speech.ClipPlayer
import com.code7.wordoftheworld.speech.LanguageTags
import com.code7.wordoftheworld.speech.Pronouncer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

sealed interface DetailUiState {
    object Loading : DetailUiState

    object NotFound : DetailUiState

    data class Ready(
        val word: Word,
        val isFavorite: Boolean,
    ) : DetailUiState
}

class DetailViewModel(
    wordId: String,
    private val packRepository: PackRepository,
    private val userRepository: UserRepository,
    val pronouncer: Pronouncer,
    private val clips: ClipPlayer = ClipPlayer.None,
) : ViewModel() {
    private val targetWordId = wordId

    val word: StateFlow<Word?> =
        packRepository.pack
            .map { pack ->
                pack?.words?.find { it.id == targetWordId }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    val isFavorite: StateFlow<Boolean> =
        combine(word, userRepository.favorites) { w, favs ->
            w != null && favs.contains(targetWordId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    val isLearned: StateFlow<Boolean> =
        userRepository.learned
            .map { targetWordId in it }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = false,
            )

    val uiState: StateFlow<DetailUiState> =
        combine(word, isFavorite) { w, isFav ->
            when {
                w == null -> DetailUiState.NotFound
                else -> DetailUiState.Ready(w, isFav)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = DetailUiState.Loading,
        )

    val pronouncerReady: StateFlow<Boolean> = pronouncer.ready

    /**
     * The bundled recording, else the English voice for a word used in English, else null: no Listen button
     * (task 553). Also null until the word has loaded.
     */
    val voice: StateFlow<Voice?> =
        word
            .map { w -> w?.let { PronunciationChooser.choose(it, clips::has) } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    fun pronounce() {
        when (val v = voice.value) {
            is Voice.Recording -> clips.play(v.audio.file)
            is Voice.English -> pronouncer.speak(v.text, LanguageTags.ENGLISH)
            null -> Unit
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            userRepository.toggleFavorite(targetWordId)
        }
    }

    fun markLearned() {
        viewModelScope.launch {
            userRepository.markLearned(targetWordId)
        }
    }
}

class DetailViewModelFactory(
    private val wordId: String,
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(
        modelClass: KClass<T>,
        extras: CreationExtras,
    ): T =
        DetailViewModel(
            wordId = wordId,
            packRepository = container.packRepository,
            userRepository = container.userRepository,
            pronouncer = container.pronouncer,
            clips = container.clipPlayer,
        ) as T
}
